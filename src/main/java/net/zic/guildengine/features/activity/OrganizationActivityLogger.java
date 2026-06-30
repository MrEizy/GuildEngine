package net.zic.guildengine.features.activity;

import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationMember;
import net.zic.guildengine.organization.OrganizationRole;
import net.zic.guildengine.organization.OrganizationRoleText;

import java.util.UUID;

public final class OrganizationActivityLogger {

    private OrganizationActivityLogger() {
    }

    public static void record(
            Organization organization,
            OrganizationActivityCategory category,
            String actionId,
            UUID actorId,
            String actorName,
            String subject,
            String detail
    ) {
        if (organization == null) {
            return;
        }

        organization.addActivityLogEntry(OrganizationActivityLogEntry.create(
                category,
                actionId,
                actorId,
                actorName(organization, actorId, actorName),
                subject,
                detail
        ));
    }

    public static String actorName(Organization organization, UUID actorId, String fallback) {
        if (fallback != null && !fallback.isBlank()) {
            return fallback;
        }

        if (organization == null || actorId == null) {
            return "";
        }

        OrganizationMember member = organization.getMember(actorId);
        if (member != null && !member.lastKnownName().isBlank()) {
            return member.lastKnownName();
        }

        return "";
    }

    public static String memberName(Organization organization, UUID memberId, String fallback) {
        if (fallback != null && !fallback.isBlank()) {
            return fallback;
        }

        if (organization == null || memberId == null) {
            return "";
        }

        OrganizationMember member = organization.getMember(memberId);
        return member == null ? "" : member.lastKnownName();
    }

    public static String roleName(Organization organization, String roleId) {
        if (organization == null || roleId == null || roleId.isBlank()) {
            return "";
        }

        OrganizationRole role = organization.getRole(roleId);
        return role == null ? "" : OrganizationRoleText.editableValue(role.displayName());
    }
}
