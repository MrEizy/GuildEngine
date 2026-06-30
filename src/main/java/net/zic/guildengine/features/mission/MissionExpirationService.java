package net.zic.guildengine.features.mission;

import net.zic.guildengine.data.GuildEngineSavedData;
import net.zic.guildengine.organization.Organization;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class MissionExpirationService {

    private final GuildEngineSavedData data;
    private final MissionRewardService rewardService;

    public MissionExpirationService(GuildEngineSavedData data, MissionRewardService rewardService) {
        this.data = data;
        this.rewardService = rewardService;
    }

    public boolean expireOrganizationMissions(Organization organization) {
        return expireOrganizationMissions(organization, System.currentTimeMillis());
    }

    public boolean expireOrganizationMissionsOncePerSweep(Organization organization) {
        long now = System.currentTimeMillis();
        if (!data.beginMissionExpirationSweep(organization.id(), now / 50L)) {
            return false;
        }
        return expireOrganizationMissions(organization, now);
    }

    public boolean expireOrganizationMissions(Organization organization, long now) {
        boolean changed = false;
        List<UUID> removableExpiredMissions = new ArrayList<>();
        for (OrganizationMission mission : organization.missions()) {
            if (mission.expireIfNeeded(now)) {
                changed = true;
            }
            if (mission.status() != MissionStatus.EXPIRED) {
                continue;
            }
            changed |= rewardService.refundExpiredRewardIfPossible(organization, mission);
            if (!mission.hasUnclaimedItemReward()) {
                removableExpiredMissions.add(mission.id());
            }
        }
        for (UUID missionId : removableExpiredMissions) {
            changed |= organization.removeMission(missionId);
        }
        if (changed) data.markChanged();
        return changed;
    }
}
