package net.zic.guildengine.features.mission;

import net.zic.guildengine.config.Config;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.tier.OrganizationTierCatalog;

import java.util.UUID;

public final class MissionLimitService {

    private MissionLimitService() {
    }

    public static MissionManager.CreateStatus creationLimitStatus(
            MissionExpirationService expirationService,
            Organization organization,
            UUID assignedMemberId
    ) {
        expirationService.expireOrganizationMissions(organization);
        if (activeMissionsFor(organization) >= Math.min(
                Config.MAX_ACTIVE_MISSIONS_PER_ORGANIZATION.get(),
                OrganizationTierCatalog.current(organization).maximumActiveMissions()
        )) {
            return MissionManager.CreateStatus.ORGANIZATION_MISSION_LIMIT;
        }
        if (assignedMemberId != null
                && activeAssignedMissionsFor(organization, assignedMemberId) >= Config.MAX_ACTIVE_MISSIONS_PER_MEMBER.get()) {
            return MissionManager.CreateStatus.MEMBER_MISSION_LIMIT;
        }
        return MissionManager.CreateStatus.SUCCESS;
    }

    public static long activeMissionsFor(Organization organization) {
        return organization.missions().stream()
                .filter(mission -> !mission.status().isTerminal())
                .count();
    }

    public static long activeAssignedMissionsFor(Organization organization, UUID memberId) {
        return organization.missions().stream()
                .filter(mission -> !mission.status().isTerminal() && mission.isAssignedTo(memberId))
                .count();
    }
}
