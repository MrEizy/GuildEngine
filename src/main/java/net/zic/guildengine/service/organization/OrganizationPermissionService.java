package net.zic.guildengine.service.organization;

import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.OrganizationRole;
import net.zic.guildengine.organization.OrganizationRoleHierarchy;

import java.util.UUID;

public final class OrganizationPermissionService {

    private OrganizationPermissionService() {
    }

    public static int memberPermissionFlags(Organization organization, UUID playerId) {
        int flags = 0;

        for (OrganizationPermission permission : OrganizationPermission.values()) {
            if (organization.hasPermission(playerId, permission)) {
                flags |= OrganizationDashboardPayload.permissionFlag(permission);
            }
        }

        return flags;
    }

    public static int rolePermissionFlags(OrganizationRole role) {
        int flags = 0;

        for (OrganizationPermission permission : OrganizationPermission.values()) {
            if (role.hasPermission(permission)) {
                flags |= OrganizationDashboardPayload.permissionFlag(permission);
            }
        }

        return flags;
    }

    public static boolean canCreateIntermediateRole(Organization organization, UUID senderId) {
        if (organization.isOwner(senderId)) {
            return true;
        }

        OrganizationRole senderRole = organization.getMemberRole(senderId);

        return organization.hasPermission(senderId, OrganizationPermission.MANAGE_ROLES)
                && OrganizationRoleHierarchy.authority(senderRole)
                > OrganizationRoleHierarchy.newIntermediateRoleAuthority();
    }

    public static boolean canManageIntermediateRole(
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

    public static boolean canManageMember(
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

        return OrganizationRoleHierarchy.outranks(senderRole, targetRole);
    }
}
