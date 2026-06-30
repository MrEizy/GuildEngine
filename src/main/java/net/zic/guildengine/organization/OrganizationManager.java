package net.zic.guildengine.organization;

import net.minecraft.server.MinecraftServer;
import net.zic.guildengine.data.GuildEngineSavedData;
import net.zic.guildengine.features.emblem.OrganizationEmblem;
import net.zic.guildengine.service.organization.OrganizationLookupService;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class OrganizationManager {

    private final OrganizationLookupService lookup;
    private final OrganizationMembershipService membership;
    private final OrganizationGovernanceService governance;

    private OrganizationManager(MinecraftServer server, GuildEngineSavedData data) {
        this.lookup = new OrganizationLookupService(data);
        this.membership = new OrganizationMembershipService(server, data);
        this.governance = new OrganizationGovernanceService(server, data);
    }

    public static OrganizationManager get(MinecraftServer server) {
        return new OrganizationManager(server, GuildEngineSavedData.get(server));
    }

    public Optional<Organization> findOrganizationForPlayer(UUID playerId) {
        return lookup.byMember(playerId);
    }

    public Optional<Organization> findOrganizationById(UUID organizationId) {
        return lookup.byId(organizationId);
    }

    public Optional<Organization> findOrganizationByName(String name) {
        return lookup.byName(name);
    }

    public List<Organization> findPendingInvitations(UUID playerId) {
        return lookup.pendingInvitationsFor(playerId);
    }

    public CreationStatus createOrganization(UUID ownerId, String ownerName, String requestedName) {
        return membership.createOrganization(ownerId, ownerName, requestedName);
    }

    public CreationStatus createOrganization(
            UUID ownerId,
            String ownerName,
            String requestedName,
            String requestedMotto
    ) {
        return membership.createOrganization(ownerId, ownerName, requestedName, requestedMotto);
    }

    public CreationStatus createOrganization(
            UUID ownerId,
            String ownerName,
            String requestedName,
            String requestedMotto,
            String requestedPresetId
    ) {
        return membership.createOrganization(ownerId, ownerName, requestedName, requestedMotto, requestedPresetId);
    }

    public CreationStatus createOrganization(
            UUID ownerId,
            String ownerName,
            String requestedName,
            String requestedMotto,
            String requestedPresetId,
            OrganizationEmblem emblem
    ) {
        return membership.createOrganization(ownerId, ownerName, requestedName, requestedMotto, requestedPresetId, emblem);
    }

    public InviteStatus inviteMember(UUID senderId, UUID targetId) {
        return membership.inviteMember(senderId, targetId);
    }

    public InviteStatus inviteMember(UUID senderId, UUID targetId, String targetName) {
        return membership.inviteMember(senderId, targetId, targetName);
    }

    public CancelInviteStatus cancelInvitation(UUID senderId, UUID targetId) {
        return membership.cancelInvitation(senderId, targetId);
    }

    public AcceptStatus acceptInvitation(UUID playerId, String playerName, String organizationName) {
        return membership.acceptInvitation(playerId, playerName, organizationName);
    }

    public AcceptStatus acceptInvitation(UUID playerId, String playerName, UUID organizationId) {
        return membership.acceptInvitation(playerId, playerName, organizationId);
    }

    public DeclineStatus declineInvitation(UUID playerId, String organizationName) {
        return membership.declineInvitation(playerId, organizationName);
    }

    public DeclineStatus declineInvitation(UUID playerId, UUID organizationId) {
        return membership.declineInvitation(playerId, organizationId);
    }

    public List<Organization> findOpenOrganizations(UUID playerId) {
        return membership.findOpenOrganizations(playerId);
    }

    public JoinStatus joinOpenOrganization(UUID playerId, String playerName, UUID organizationId) {
        return membership.joinOpenOrganization(playerId, playerName, organizationId);
    }

    public LeaveStatus leaveOrganization(UUID playerId) {
        return membership.leaveOrganization(playerId);
    }

    public KickStatus kickMember(UUID senderId, UUID targetId) {
        return membership.kickMember(senderId, targetId);
    }

    public RoleChangeStatus changeMemberRole(UUID senderId, UUID targetId, String roleId) {
        return governance.changeMemberRole(senderId, targetId, roleId);
    }

    public PermissionChangeStatus setRolePermission(
            UUID senderId,
            String roleId,
            OrganizationPermission permission,
            boolean enabled
    ) {
        return governance.setRolePermission(senderId, roleId, permission, enabled);
    }

    public CustomRoleStatus createCustomRole(UUID senderId, String requestedName) {
        return governance.createCustomRole(senderId, requestedName);
    }

    public CustomRoleStatus renameRole(UUID senderId, String roleId, String requestedName) {
        return governance.renameRole(senderId, roleId, requestedName);
    }

    public CustomRoleStatus deleteCustomRole(UUID senderId, String roleId) {
        return governance.deleteCustomRole(senderId, roleId);
    }

    public int maximumMembersFor(Organization organization) {
        return membership.maximumMembersFor(organization);
    }

    public SettingsChangeStatus setFriendlyFire(UUID senderId, boolean enabled) {
        return governance.setFriendlyFire(senderId, enabled);
    }

    public SettingsChangeStatus setRecruitmentMode(UUID senderId, RecruitmentMode mode) {
        return governance.setRecruitmentMode(senderId, mode);
    }

    public SettingsChangeStatus setMemberLimit(UUID senderId, int requestedLimit) {
        return governance.setMemberLimit(senderId, requestedLimit);
    }

    public RenameStatus renameOrganization(UUID senderId, String requestedName) {
        return governance.renameOrganization(senderId, requestedName);
    }

    public LeaderTitleStatus setLeaderTitle(UUID senderId, String requestedTitle) {
        return governance.setLeaderTitle(senderId, requestedTitle);
    }

    public MottoStatus setMotto(UUID senderId, String requestedMotto) {
        return governance.setMotto(senderId, requestedMotto);
    }

    public EmblemChangeStatus setEmblem(UUID senderId, OrganizationEmblem emblem) {
        return governance.setEmblem(senderId, emblem);
    }

    public DisbandStatus disbandOrganization(UUID senderId) {
        return membership.disbandOrganization(senderId);
    }

    public void refreshKnownName(UUID playerId, String playerName) {
        membership.refreshKnownName(playerId, playerName);
    }

    public enum CreationStatus {
        SUCCESS,
        INVALID_NAME,
        INVALID_MOTTO,
        PRESET_ROLE_LIMIT,
        ORGANIZATION_LIMIT_REACHED,
        NAME_TAKEN,
        ALREADY_IN_ORGANIZATION
    }

    public enum InviteStatus {
        SUCCESS,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        TARGET_ALREADY_IN_ORGANIZATION,
        ORGANIZATION_FULL,
        INVITATION_LIMIT_REACHED,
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
