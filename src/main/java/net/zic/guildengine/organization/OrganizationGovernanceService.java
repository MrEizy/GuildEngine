package net.zic.guildengine.organization;

import net.minecraft.server.MinecraftServer;
import net.zic.guildengine.Config;
import net.zic.guildengine.data.GuildEngineSavedData;
import net.zic.guildengine.organization.tier.OrganizationTierCatalog;
import net.zic.guildengine.emblem.OrganizationEmblem;
import net.zic.guildengine.territory.TerritoryManager;

import java.util.Optional;
import java.util.UUID;

import net.zic.guildengine.organization.OrganizationManager.CustomRoleStatus;
import net.zic.guildengine.organization.OrganizationManager.EmblemChangeStatus;
import net.zic.guildengine.organization.OrganizationManager.LeaderTitleStatus;
import net.zic.guildengine.organization.OrganizationManager.MottoStatus;
import net.zic.guildengine.organization.OrganizationManager.PermissionChangeStatus;
import net.zic.guildengine.organization.OrganizationManager.RenameStatus;
import net.zic.guildengine.organization.OrganizationManager.RoleChangeStatus;
import net.zic.guildengine.organization.OrganizationManager.SettingsChangeStatus;

public final class OrganizationGovernanceService {

    private final MinecraftServer server;
    private final GuildEngineSavedData data;

    public OrganizationGovernanceService(MinecraftServer server, GuildEngineSavedData data) {
        this.server = server;
        this.data = data;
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

        if (!organization.hasPermission(senderId, OrganizationPermission.MANAGE_ROLES)) {
            return RoleChangeStatus.NO_PERMISSION;
        }

        if (organization.isOwner(targetId)) {
            return RoleChangeStatus.CANNOT_CHANGE_OWNER;
        }

        if (!organization.containsMember(targetId)) {
            return RoleChangeStatus.TARGET_NOT_IN_ORGANIZATION;
        }

        OrganizationRole assignedRole = organization.getRole(roleId);
        OrganizationRole targetRole = organization.getMemberRole(targetId);

        if (assignedRole == null || Organization.OWNER_ROLE_ID.equals(roleId)) {
            return RoleChangeStatus.INVALID_ROLE;
        }

        if (!organization.isOwner(senderId)) {
            OrganizationRole senderRole = organization.getMemberRole(senderId);

            if (senderRole == null
                    || targetRole == null
                    || !OrganizationRoleHierarchy.outranks(senderRole, targetRole)
                    || !OrganizationRoleHierarchy.outranks(senderRole, assignedRole)) {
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

        if (!organization.hasPermission(senderId, OrganizationPermission.MANAGE_ROLES)) {
            return PermissionChangeStatus.NO_PERMISSION;
        }

        if (Organization.OWNER_ROLE_ID.equals(roleId)) {
            return PermissionChangeStatus.CANNOT_EDIT_OWNER;
        }

        OrganizationRole editedRole = organization.getRole(roleId);

        if (editedRole == null) {
            return PermissionChangeStatus.INVALID_ROLE;
        }

        if (!organization.isOwner(senderId)) {
            OrganizationRole senderRole = organization.getMemberRole(senderId);
            int resultingAuthority = OrganizationRoleHierarchy.authorityWithPermission(
                    editedRole,
                    permission,
                    enabled
            );

            if (senderRole == null
                    || !OrganizationRoleHierarchy.outranks(senderRole, editedRole)
                    || resultingAuthority >= OrganizationRoleHierarchy.authority(senderRole)) {
                return PermissionChangeStatus.NO_PERMISSION;
            }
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

        if (!canCreateIntermediateRole(organization, senderId)) {
            return CustomRoleStatus.NO_PERMISSION;
        }

        String roleName = requestedName.strip();

        if (!OrganizationInputPolicy.isValidRoleName(roleName)) {
            return CustomRoleStatus.INVALID_NAME;
        }

        if (organization.hasRoleNamed(roleName)) {
            return CustomRoleStatus.NAME_TAKEN;
        }

        if (organization.customRoleCount() >= Math.min(
                Config.MAX_CUSTOM_ROLES.get(),
                OrganizationTierCatalog.current(organization).maximumCustomRoles()
        )) {
            return CustomRoleStatus.ROLE_LIMIT_REACHED;
        }

        organization.createCustomRole(roleName);
        data.markChanged();

        return CustomRoleStatus.SUCCESS;
    }

    public CustomRoleStatus renameRole(
            UUID senderId,
            String roleId,
            String requestedName
    ) {
        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return CustomRoleStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();
        OrganizationRole editedRole = organization.getRole(roleId);

        if (editedRole == null || Organization.OWNER_ROLE_ID.equals(roleId)) {
            return CustomRoleStatus.INVALID_ROLE;
        }

        if (Organization.MEMBER_ROLE_ID.equals(roleId)) {
            if (!organization.isOwner(senderId)) {
                return CustomRoleStatus.NO_PERMISSION;
            }
        } else if (!organization.isCustomRole(roleId)
                || !canManageIntermediateRole(organization, senderId, editedRole)) {
            return CustomRoleStatus.NO_PERMISSION;
        }

        String roleName = requestedName.strip();

        if (!OrganizationInputPolicy.isValidRoleName(roleName)) {
            return CustomRoleStatus.INVALID_NAME;
        }

        if (editedRole.displayName().equalsIgnoreCase(roleName)) {
            return CustomRoleStatus.NO_CHANGE;
        }

        if (organization.hasRoleNamed(roleName)) {
            return CustomRoleStatus.NAME_TAKEN;
        }

        organization.renameRole(roleId, roleName);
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
        OrganizationRole editedRole = organization.getRole(roleId);

        if (!organization.isCustomRole(roleId) || editedRole == null) {
            return CustomRoleStatus.INVALID_ROLE;
        }

        if (!canManageIntermediateRole(organization, senderId, editedRole)) {
            return CustomRoleStatus.NO_PERMISSION;
        }

        organization.deleteCustomRole(roleId);
        data.markChanged();

        return CustomRoleStatus.SUCCESS;
    }

    private boolean canCreateIntermediateRole(Organization organization, UUID senderId) {
        if (organization.isOwner(senderId)) {
            return true;
        }

        OrganizationRole senderRole = organization.getMemberRole(senderId);

        return organization.hasPermission(senderId, OrganizationPermission.MANAGE_ROLES)
                && OrganizationRoleHierarchy.authority(senderRole)
                > OrganizationRoleHierarchy.newIntermediateRoleAuthority();
    }

    private boolean canManageIntermediateRole(
            Organization organization,
            UUID senderId,
            OrganizationRole editedRole
    ) {
        if (organization.isOwner(senderId)) {
            return true;
        }

        OrganizationRole senderRole = organization.getMemberRole(senderId);

        return organization.hasPermission(senderId, OrganizationPermission.MANAGE_ROLES)
                && OrganizationRoleHierarchy.outranks(senderRole, editedRole);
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
                || requestedLimit > Math.min(
                        Config.MAX_MEMBERS.get(),
                        OrganizationTierCatalog.current(organization).maximumMembers()
                )) {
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

        if (!OrganizationInputPolicy.isValidName(name)) {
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

        if (!OrganizationInputPolicy.isValidLeaderTitle(title)) {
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

        if (!OrganizationInputPolicy.isValidMotto(motto)) {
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

}
