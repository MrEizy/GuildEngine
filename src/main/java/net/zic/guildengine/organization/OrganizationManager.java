package net.zic.guildengine.organization;

import net.minecraft.server.MinecraftServer;
import net.zic.guildengine.Config;
import net.zic.guildengine.data.GuildEngineSavedData;
import net.zic.guildengine.emblem.OrganizationEmblem;
import net.zic.guildengine.territory.TerritoryManager;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class OrganizationManager {

    private static final int MIN_NAME_LENGTH = 3;
    private static final int MAX_NAME_LENGTH = 32;

    private static final int MIN_ROLE_NAME_LENGTH = 2;
    private static final int MAX_ROLE_NAME_LENGTH = 20;

    private static final int MIN_LEADER_TITLE_LENGTH = 2;
    private static final int MAX_LEADER_TITLE_LENGTH = 32;
    private static final int MAX_MOTTO_LENGTH = 64;

    private final MinecraftServer server;
    private final GuildEngineSavedData data;

    private OrganizationManager(MinecraftServer server, GuildEngineSavedData data) {
        this.server = server;
        this.data = data;
    }

    public static OrganizationManager get(MinecraftServer server) {
        return new OrganizationManager(server, GuildEngineSavedData.get(server));
    }

    public Optional<Organization> findOrganizationForPlayer(UUID playerId) {
        return data.findByMember(playerId);
    }

    public Optional<Organization> findOrganizationById(UUID organizationId) {
        return data.findById(organizationId);
    }

    public Optional<Organization> findOrganizationByName(String name) {
        return data.findByName(name.strip());
    }

    public List<Organization> findPendingInvitations(UUID playerId) {
        return data.organizations().stream()
                .filter(organization -> organization.hasPendingInvite(playerId))
                .toList();
    }

    public CreationStatus createOrganization(
            UUID ownerId,
            String ownerName,
            String requestedName
    ) {
        return createOrganization(ownerId, ownerName, requestedName, "");
    }

    public CreationStatus createOrganization(
            UUID ownerId,
            String ownerName,
            String requestedName,
            String requestedMotto
    ) {
        String name = requestedName.strip();
        String motto = requestedMotto == null ? "" : requestedMotto.strip();

        if (!isValidName(name)) {
            return CreationStatus.INVALID_NAME;
        }

        if (!isValidMotto(motto)) {
            return CreationStatus.INVALID_MOTTO;
        }

        if (data.findByMember(ownerId).isPresent()) {
            return CreationStatus.ALREADY_IN_ORGANIZATION;
        }

        if (data.hasOrganizationNamed(name)) {
            return CreationStatus.NAME_TAKEN;
        }

        data.addOrganization(
                Organization.create(
                        name,
                        ownerId,
                        ownerName,
                        Config.DEFAULT_FRIENDLY_FIRE.get(),
                        Config.MAX_MEMBERS.get(),
                        Config.LEADER_TITLE.get(),
                        motto
                )
        );

        return CreationStatus.SUCCESS;
    }

    public InviteStatus inviteMember(UUID senderId, UUID targetId) {
        return inviteMember(senderId, targetId, "");
    }

    public InviteStatus inviteMember(
            UUID senderId,
            UUID targetId,
            String targetName
    ) {
        Optional<Organization> senderOrganization =
                data.findByMember(senderId);

        if (senderOrganization.isEmpty()) {
            return InviteStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = senderOrganization.get();

        if (!organization.hasPermission(
                senderId,
                OrganizationPermission.INVITE_MEMBERS
        )) {
            return InviteStatus.NO_PERMISSION;
        }

        if (data.findByMember(targetId).isPresent()) {
            return InviteStatus.TARGET_ALREADY_IN_ORGANIZATION;
        }

        if (organization.settings().recruitmentMode() == RecruitmentMode.CLOSED) {
            return InviteStatus.RECRUITMENT_CLOSED;
        }

        if (organization.memberCount() >= maximumMembersFor(organization)) {
            return InviteStatus.ORGANIZATION_FULL;
        }

        if (!organization.addInvitation(targetId, targetName)) {
            return InviteStatus.ALREADY_INVITED;
        }

        data.markChanged();

        return InviteStatus.SUCCESS;
    }

    public CancelInviteStatus cancelInvitation(
            UUID senderId,
            UUID targetId
    ) {
        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return CancelInviteStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (!organization.hasPermission(
                senderId,
                OrganizationPermission.INVITE_MEMBERS
        )) {
            return CancelInviteStatus.NO_PERMISSION;
        }

        if (!organization.removeInvitation(targetId)) {
            return CancelInviteStatus.INVITATION_NOT_FOUND;
        }

        data.markChanged();

        return CancelInviteStatus.SUCCESS;
    }

    public AcceptStatus acceptInvitation(
            UUID playerId,
            String playerName,
            String requestedOrganizationName
    ) {
        Optional<Organization> result =
                data.findByName(requestedOrganizationName.strip());

        return result.map(organization ->
                acceptInvitation(playerId, playerName, organization.id())
        ).orElse(AcceptStatus.ORGANIZATION_NOT_FOUND);
    }

    public AcceptStatus acceptInvitation(
            UUID playerId,
            String playerName,
            UUID organizationId
    ) {
        if (data.findByMember(playerId).isPresent()) {
            return AcceptStatus.ALREADY_IN_ORGANIZATION;
        }

        Optional<Organization> result = data.findById(organizationId);

        if (result.isEmpty()) {
            return AcceptStatus.ORGANIZATION_NOT_FOUND;
        }

        Organization organization = result.get();

        if (!organization.hasPendingInvite(playerId)) {
            return AcceptStatus.NOT_INVITED;
        }

        if (organization.memberCount() >= maximumMembersFor(organization)) {
            return AcceptStatus.ORGANIZATION_FULL;
        }

        organization.addMember(playerId, playerName);
        clearInvitationsFor(playerId);

        data.markChanged();

        return AcceptStatus.SUCCESS;
    }

    public DeclineStatus declineInvitation(
            UUID playerId,
            String requestedOrganizationName
    ) {
        Optional<Organization> result =
                data.findByName(requestedOrganizationName.strip());

        if (result.isEmpty()) {
            return DeclineStatus.ORGANIZATION_NOT_FOUND;
        }

        return declineInvitation(playerId, result.get().id());
    }

    public DeclineStatus declineInvitation(
            UUID playerId,
            UUID organizationId
    ) {
        Optional<Organization> result = data.findById(organizationId);

        if (result.isEmpty()) {
            return DeclineStatus.ORGANIZATION_NOT_FOUND;
        }

        Organization organization = result.get();

        if (!organization.removeInvitation(playerId)) {
            return DeclineStatus.NOT_INVITED;
        }

        data.markChanged();

        return DeclineStatus.SUCCESS;
    }


    public List<Organization> findOpenOrganizations(UUID playerId) {
        if (data.findByMember(playerId).isPresent()) {
            return List.of();
        }

        return data.organizations().stream()
                .filter(organization ->
                        organization.settings().recruitmentMode() == RecruitmentMode.OPEN
                )
                .filter(organization ->
                        organization.memberCount() < maximumMembersFor(organization)
                )
                .sorted((left, right) -> left.name().compareToIgnoreCase(right.name()))
                .toList();
    }

    public JoinStatus joinOpenOrganization(
            UUID playerId,
            String playerName,
            UUID organizationId
    ) {
        if (data.findByMember(playerId).isPresent()) {
            return JoinStatus.ALREADY_IN_ORGANIZATION;
        }

        Optional<Organization> result = data.findById(organizationId);

        if (result.isEmpty()) {
            return JoinStatus.ORGANIZATION_NOT_FOUND;
        }

        Organization organization = result.get();

        if (organization.settings().recruitmentMode() != RecruitmentMode.OPEN) {
            return JoinStatus.NOT_OPEN;
        }

        if (organization.memberCount() >= maximumMembersFor(organization)) {
            return JoinStatus.ORGANIZATION_FULL;
        }

        organization.addMember(playerId, playerName);
        clearInvitationsFor(playerId);
        data.markChanged();

        return JoinStatus.SUCCESS;
    }

    public LeaveStatus leaveOrganization(UUID playerId) {
        Optional<Organization> result = data.findByMember(playerId);

        if (result.isEmpty()) {
            return LeaveStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (organization.isOwner(playerId)) {
            return LeaveStatus.OWNER_MUST_DISBAND;
        }

        organization.removeMember(playerId);
        data.markChanged();

        return LeaveStatus.SUCCESS;
    }

    public KickStatus kickMember(UUID senderId, UUID targetId) {
        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return KickStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (!organization.hasPermission(
                senderId,
                OrganizationPermission.REMOVE_MEMBERS
        )) {
            return KickStatus.NO_PERMISSION;
        }

        if (organization.isOwner(targetId)) {
            return KickStatus.CANNOT_KICK_OWNER;
        }

        if (!organization.containsMember(targetId)) {
            return KickStatus.TARGET_NOT_IN_ORGANIZATION;
        }

        if (!canManageMember(organization, senderId, targetId)) {
            return KickStatus.NO_PERMISSION;
        }

        organization.removeMember(targetId);
        data.markChanged();

        return KickStatus.SUCCESS;
    }

    public RoleChangeStatus changeMemberRole(
            UUID senderId,
            UUID targetId,
            String roleId
    ) {
        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return RoleChangeStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (!organization.hasPermission(
                senderId,
                OrganizationPermission.MANAGE_ROLES
        )) {
            return RoleChangeStatus.NO_PERMISSION;
        }

        if (organization.isOwner(targetId)) {
            return RoleChangeStatus.CANNOT_CHANGE_OWNER;
        }

        if (!organization.containsMember(targetId)) {
            return RoleChangeStatus.TARGET_NOT_IN_ORGANIZATION;
        }

        OrganizationRole assignedRole = organization.getRole(roleId);

        if (assignedRole == null || Organization.OWNER_ROLE_ID.equals(roleId)) {
            return RoleChangeStatus.INVALID_ROLE;
        }

        if (!organization.isOwner(senderId)) {
            OrganizationRole senderRole = organization.getMemberRole(senderId);

            if (senderRole == null || assignedRole.priority() >= senderRole.priority()) {
                return RoleChangeStatus.NO_PERMISSION;
            }
        }

        if (!organization.setMemberRole(targetId, roleId)) {
            return RoleChangeStatus.NO_CHANGE;
        }

        data.markChanged();

        return RoleChangeStatus.SUCCESS;
    }

    public PermissionChangeStatus setRolePermission(
            UUID senderId,
            String roleId,
            OrganizationPermission permission,
            boolean enabled
    ) {
        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return PermissionChangeStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (!organization.isOwner(senderId)) {
            return PermissionChangeStatus.NO_PERMISSION;
        }

        if (Organization.OWNER_ROLE_ID.equals(roleId)) {
            return PermissionChangeStatus.CANNOT_EDIT_OWNER;
        }

        if (organization.getRole(roleId) == null) {
            return PermissionChangeStatus.INVALID_ROLE;
        }

        if (!organization.setRolePermission(roleId, permission, enabled)) {
            return PermissionChangeStatus.NO_CHANGE;
        }

        data.markChanged();

        return PermissionChangeStatus.SUCCESS;
    }

    public CustomRoleStatus createCustomRole(
            UUID senderId,
            String requestedName
    ) {
        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return CustomRoleStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (!organization.isOwner(senderId)) {
            return CustomRoleStatus.NO_PERMISSION;
        }

        String roleName = requestedName.strip();

        if (!isValidRoleName(roleName)) {
            return CustomRoleStatus.INVALID_NAME;
        }

        if (organization.hasRoleNamed(roleName)) {
            return CustomRoleStatus.NAME_TAKEN;
        }

        if (organization.customRoleCount() >= Config.MAX_CUSTOM_ROLES.get()) {
            return CustomRoleStatus.ROLE_LIMIT_REACHED;
        }

        organization.createCustomRole(roleName);
        data.markChanged();

        return CustomRoleStatus.SUCCESS;
    }

    public CustomRoleStatus renameCustomRole(
            UUID senderId,
            String roleId,
            String requestedName
    ) {
        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return CustomRoleStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (!organization.isOwner(senderId)) {
            return CustomRoleStatus.NO_PERMISSION;
        }

        if (!organization.isCustomRole(roleId) || organization.getRole(roleId) == null) {
            return CustomRoleStatus.INVALID_ROLE;
        }

        String roleName = requestedName.strip();

        if (!isValidRoleName(roleName)) {
            return CustomRoleStatus.INVALID_NAME;
        }

        OrganizationRole existingRole = organization.getRole(roleId);
        if (existingRole.displayName().equalsIgnoreCase(roleName)) {
            return CustomRoleStatus.NO_CHANGE;
        }

        if (organization.hasRoleNamed(roleName)) {
            return CustomRoleStatus.NAME_TAKEN;
        }

        organization.renameCustomRole(roleId, roleName);
        data.markChanged();

        return CustomRoleStatus.SUCCESS;
    }

    public CustomRoleStatus deleteCustomRole(
            UUID senderId,
            String roleId
    ) {
        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return CustomRoleStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (!organization.isOwner(senderId)) {
            return CustomRoleStatus.NO_PERMISSION;
        }

        if (!organization.isCustomRole(roleId) || organization.getRole(roleId) == null) {
            return CustomRoleStatus.INVALID_ROLE;
        }

        organization.deleteCustomRole(roleId);
        data.markChanged();

        return CustomRoleStatus.SUCCESS;
    }

    public int maximumMembersFor(Organization organization) {
        return Math.min(organization.settings().memberLimit(), Config.MAX_MEMBERS.get());
    }

    public SettingsChangeStatus setFriendlyFire(
            UUID senderId,
            boolean enabled
    ) {
        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return SettingsChangeStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (!organization.hasPermission(senderId, OrganizationPermission.CHANGE_SETTINGS)) {
            return SettingsChangeStatus.NO_PERMISSION;
        }

        if (!organization.settings().setFriendlyFire(enabled)) {
            return SettingsChangeStatus.NO_CHANGE;
        }

        data.markChanged();
        return SettingsChangeStatus.SUCCESS;
    }

    public SettingsChangeStatus setRecruitmentMode(
            UUID senderId,
            RecruitmentMode mode
    ) {
        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return SettingsChangeStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (!organization.hasPermission(senderId, OrganizationPermission.CHANGE_SETTINGS)) {
            return SettingsChangeStatus.NO_PERMISSION;
        }

        if (!organization.settings().setRecruitmentMode(mode)) {
            return SettingsChangeStatus.NO_CHANGE;
        }

        data.markChanged();
        return SettingsChangeStatus.SUCCESS;
    }

    public SettingsChangeStatus setMemberLimit(
            UUID senderId,
            int requestedLimit
    ) {
        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return SettingsChangeStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (!organization.hasPermission(senderId, OrganizationPermission.CHANGE_SETTINGS)) {
            return SettingsChangeStatus.NO_PERMISSION;
        }

        if (requestedLimit < Math.max(2, organization.memberCount())
                || requestedLimit > Config.MAX_MEMBERS.get()) {
            return SettingsChangeStatus.INVALID_VALUE;
        }

        if (!organization.settings().setMemberLimit(requestedLimit)) {
            return SettingsChangeStatus.NO_CHANGE;
        }

        data.markChanged();
        return SettingsChangeStatus.SUCCESS;
    }

    public RenameStatus renameOrganization(
            UUID senderId,
            String requestedName
    ) {
        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return RenameStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (!organization.hasPermission(senderId, OrganizationPermission.CHANGE_SETTINGS)) {
            return RenameStatus.NO_PERMISSION;
        }

        String name = requestedName.strip();

        if (!isValidName(name)) {
            return RenameStatus.INVALID_NAME;
        }

        if (organization.name().equalsIgnoreCase(name)) {
            return RenameStatus.NO_CHANGE;
        }

        if (data.hasOrganizationNamed(name)) {
            return RenameStatus.NAME_TAKEN;
        }

        organization.rename(name);
        data.markChanged();

        return RenameStatus.SUCCESS;
    }

    public LeaderTitleStatus setLeaderTitle(
            UUID senderId,
            String requestedTitle
    ) {
        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return LeaderTitleStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (!organization.isOwner(senderId)) {
            return LeaderTitleStatus.NO_PERMISSION;
        }

        String title = requestedTitle.strip();

        if (title.length() < MIN_LEADER_TITLE_LENGTH
                || title.length() > MAX_LEADER_TITLE_LENGTH
                || title.chars().anyMatch(Character::isISOControl)) {
            return LeaderTitleStatus.INVALID_TITLE;
        }

        if (!organization.settings().setLeaderTitle(title)) {
            return LeaderTitleStatus.NO_CHANGE;
        }

        data.markChanged();
        return LeaderTitleStatus.SUCCESS;
    }

    public MottoStatus setMotto(
            UUID senderId,
            String requestedMotto
    ) {
        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return MottoStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (!organization.hasPermission(senderId, OrganizationPermission.CHANGE_SETTINGS)) {
            return MottoStatus.NO_PERMISSION;
        }

        String motto = requestedMotto == null ? "" : requestedMotto.strip();

        if (!isValidMotto(motto)) {
            return MottoStatus.INVALID_MOTTO;
        }

        if (!organization.settings().setMotto(motto)) {
            return MottoStatus.NO_CHANGE;
        }

        data.markChanged();
        return MottoStatus.SUCCESS;
    }

    public EmblemChangeStatus setEmblem(
            UUID senderId,
            OrganizationEmblem emblem
    ) {
        if (!Config.ENABLE_EMBLEMS.get()) {
            return EmblemChangeStatus.FEATURE_DISABLED;
        }

        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return EmblemChangeStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (!organization.hasPermission(senderId, OrganizationPermission.EDIT_EMBLEM)) {
            return EmblemChangeStatus.NO_PERMISSION;
        }

        if (!organization.setEmblem(emblem)) {
            return EmblemChangeStatus.NO_CHANGE;
        }

        data.markChanged();
        TerritoryManager.get(server).syncOrganizationEmblem(organization);
        return EmblemChangeStatus.SUCCESS;
    }

    public DisbandStatus disbandOrganization(UUID senderId) {
        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return DisbandStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (!organization.isOwner(senderId)) {
            return DisbandStatus.NO_PERMISSION;
        }


        TerritoryManager.get(server).removeAnchorsForOrganization(organization.id());
        data.removeOrganization(organization.id());

        return DisbandStatus.SUCCESS;
    }

    public void refreshKnownName(UUID playerId, String playerName) {
        Optional<Organization> membership = data.findByMember(playerId);

        if (membership.isPresent()
                && membership.get().updateKnownName(playerId, playerName)) {
            data.markChanged();
        }

        for (Organization organization : data.organizations()) {
            if (organization.updateInvitationKnownName(playerId, playerName)) {
                data.markChanged();
            }
        }
    }

    private boolean canManageMember(
            Organization organization,
            UUID senderId,
            UUID targetId
    ) {
        if (organization.isOwner(senderId)) {
            return true;
        }

        OrganizationRole senderRole = organization.getMemberRole(senderId);
        OrganizationRole targetRole = organization.getMemberRole(targetId);

        if (senderRole == null || targetRole == null) {
            return false;
        }

        return senderRole.priority() > targetRole.priority();
    }

    private void clearInvitationsFor(UUID playerId) {
        for (Organization organization : data.organizations()) {
            organization.removeInvitation(playerId);
        }
    }

    private boolean isValidName(String name) {
        if (name.length() < MIN_NAME_LENGTH || name.length() > MAX_NAME_LENGTH) {
            return false;
        }

        return name.chars().noneMatch(Character::isISOControl);
    }

    private boolean isValidRoleName(String name) {
        if (name.length() < MIN_ROLE_NAME_LENGTH || name.length() > MAX_ROLE_NAME_LENGTH) {
            return false;
        }

        return name.chars().noneMatch(Character::isISOControl);
    }

    private static boolean isValidMotto(String motto) {
        return motto.length() <= MAX_MOTTO_LENGTH
                && motto.chars().noneMatch(Character::isISOControl);
    }

    public enum CreationStatus {
        SUCCESS,
        INVALID_NAME,
        INVALID_MOTTO,
        NAME_TAKEN,
        ALREADY_IN_ORGANIZATION
    }

    public enum InviteStatus {
        SUCCESS,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        TARGET_ALREADY_IN_ORGANIZATION,
        ORGANIZATION_FULL,
        ALREADY_INVITED,
        RECRUITMENT_CLOSED
    }

    public enum CancelInviteStatus {
        SUCCESS,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        INVITATION_NOT_FOUND
    }

    public enum AcceptStatus {
        SUCCESS,
        ORGANIZATION_NOT_FOUND,
        NOT_INVITED,
        ORGANIZATION_FULL,
        ALREADY_IN_ORGANIZATION
    }

    public enum DeclineStatus {
        SUCCESS,
        ORGANIZATION_NOT_FOUND,
        NOT_INVITED
    }

    public enum JoinStatus {
        SUCCESS,
        ORGANIZATION_NOT_FOUND,
        NOT_OPEN,
        ORGANIZATION_FULL,
        ALREADY_IN_ORGANIZATION
    }

    public enum LeaveStatus {
        SUCCESS,
        NOT_IN_ORGANIZATION,
        OWNER_MUST_DISBAND
    }

    public enum KickStatus {
        SUCCESS,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        CANNOT_KICK_OWNER,
        TARGET_NOT_IN_ORGANIZATION
    }

    public enum RoleChangeStatus {
        SUCCESS,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        CANNOT_CHANGE_OWNER,
        TARGET_NOT_IN_ORGANIZATION,
        INVALID_ROLE,
        NO_CHANGE
    }

    public enum PermissionChangeStatus {
        SUCCESS,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        CANNOT_EDIT_OWNER,
        INVALID_ROLE,
        NO_CHANGE
    }

    public enum CustomRoleStatus {
        SUCCESS,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        INVALID_NAME,
        NAME_TAKEN,
        ROLE_LIMIT_REACHED,
        INVALID_ROLE,
        NO_CHANGE
    }

    public enum SettingsChangeStatus {
        SUCCESS,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        INVALID_VALUE,
        NO_CHANGE
    }

    public enum RenameStatus {
        SUCCESS,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        INVALID_NAME,
        NAME_TAKEN,
        NO_CHANGE
    }

    public enum LeaderTitleStatus {
        SUCCESS,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        INVALID_TITLE,
        NO_CHANGE
    }

    public enum MottoStatus {
        SUCCESS,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        INVALID_MOTTO,
        NO_CHANGE
    }

    public enum EmblemChangeStatus {
        SUCCESS,
        FEATURE_DISABLED,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        NO_CHANGE
    }

    public enum DisbandStatus {
        SUCCESS,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION
    }
}