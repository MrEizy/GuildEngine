package net.zic.guildengine.features.mission;

import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.OrganizationRole;
import net.zic.guildengine.organization.OrganizationRoleHierarchy;

import java.util.UUID;

public final class MissionAccess {

    private MissionAccess() {
    }

    public static boolean canAssignTo(Organization organization, UUID senderId, UUID targetId) {
        if (targetId == null || senderId.equals(targetId) || organization.isOwner(targetId)) return false;
        if (organization.isOwner(senderId)) return organization.containsMember(targetId);
        OrganizationRole senderRole = organization.getMemberRole(senderId);
        OrganizationRole targetRole = organization.getMemberRole(targetId);
        return senderRole != null && targetRole != null && OrganizationRoleHierarchy.outranks(senderRole, targetRole);
    }

    public static boolean canAssignToRole(Organization organization, UUID senderId, String targetRoleId) {
        if (targetRoleId == null || targetRoleId.isBlank()) return true;
        OrganizationRole targetRole = organization.getRole(targetRoleId);
        if (targetRole == null || Organization.OWNER_ROLE_ID.equals(targetRole.id())) return false;
        if (organization.isOwner(senderId)) return true;
        OrganizationRole senderRole = organization.getMemberRole(senderId);
        return senderRole != null && OrganizationRoleHierarchy.outranks(senderRole, targetRole);
    }

    public static boolean canClaimOpenMission(Organization organization, UUID viewerId, OrganizationMission mission) {
        return (mission.isOpenForClaim() || mission.canJoinCompetition(viewerId))
                && canAssignTo(organization, mission.assignedById(), viewerId)
                && memberMatchesTargetRole(organization, viewerId, mission);
    }

    public static boolean canReview(Organization organization, UUID viewerId, OrganizationMission mission) {
        UUID assignee = mission.assignedMemberId();
        return assignee != null
                && organization.hasPermission(viewerId, OrganizationPermission.ASSIGN_MISSIONS)
                && canAssignTo(organization, viewerId, assignee);
    }

    public static boolean canCancel(Organization organization, UUID viewerId, OrganizationMission mission) {
        if (!organization.hasPermission(viewerId, OrganizationPermission.ASSIGN_MISSIONS)) return false;
        if (mission.assignedMemberId() != null) return canReview(organization, viewerId, mission);
        return organization.isOwner(viewerId) || viewerId.equals(mission.assignedById()) || canAssignTo(organization, viewerId, mission.assignedById());
    }

    public static boolean canReclaimExpiredReward(Organization organization, UUID viewerId, OrganizationMission mission) {
        return mission.status() == MissionStatus.EXPIRED
                && mission.hasUnclaimedItemReward()
                && organization.hasPermission(viewerId, OrganizationPermission.ASSIGN_MISSIONS);
    }

    private static boolean memberMatchesTargetRole(Organization organization, UUID memberId, OrganizationMission mission) {
        if (!mission.hasTargetRole()) return true;
        OrganizationRole role = organization.getMemberRole(memberId);
        return role != null && role.id().equals(mission.targetRoleId());
    }
}
