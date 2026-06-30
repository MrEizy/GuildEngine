package net.zic.guildengine.network.payload.dashboard;

import net.zic.guildengine.config.Config;
import net.zic.guildengine.features.mission.MissionAssignmentMode;
import net.zic.guildengine.features.mission.MissionManager;
import net.zic.guildengine.features.mission.MissionObjective;
import net.zic.guildengine.features.mission.MissionObjectiveType;
import net.zic.guildengine.features.mission.MissionStatus;
import net.zic.guildengine.features.mission.OrganizationMission;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.MissionView;
import net.zic.guildengine.util.GuildEngineGuardrails;

import java.util.Comparator;

public final class MissionsPayloadBuilder implements DashboardPayloadBuilder {
    @Override
    public void build(DashboardPayloadContext context, DashboardPayloadDraft draft) {
        if (context.organization().isEmpty()
                || !Config.ENABLE_MISSIONS.get()
                || !context.includeForPanel(DashboardPanelId.includesMissions(context.panelId()))) {
            return;
        }

        var organization = context.organization().get();
        var missionManager = context.services().missions();
        missionManager.expireOrganizationMissionsOncePerSweep(organization);
        long now = System.currentTimeMillis();

        draft.missions = organization.missions().stream()
                .filter(mission -> mission.status() != MissionStatus.CANCELLED)
                .sorted(
                        Comparator.comparingInt(
                                        (OrganizationMission mission) -> mission.status().sortOrder()
                                )
                                .thenComparing(
                                        Comparator.comparingLong(OrganizationMission::createdAt).reversed()
                                )
                )
                .limit(GuildEngineGuardrails.missionDashboardLimit())
                .map(mission -> {
                    MissionObjective displayedObjective = mission.objectiveFor(context.player().getUUID());
                    return new MissionView(
                            mission.id().toString(),
                            mission.title(),
                            mission.description(),
                            mission.rewardText(),
                            mission.hasItemReward() ? mission.itemReward().getHoverName().getString() : "",
                            mission.itemRewardCount(),
                            mission.unclaimedItemRewardCount(),
                            mission.assignmentMode().id(),
                            mission.targetRoleId(),
                            DashboardPayloadViews.resolveMissionRoleName(organization, mission.targetRoleId()),
                            mission.participantCount(),
                            mission.assignedMemberId() == null
                                    ? ""
                                    : DashboardPayloadViews.resolveMissionMemberName(context.server(), organization, mission.assignedMemberId()),
                            DashboardPayloadViews.resolveMissionMemberName(context.server(), organization, mission.assignedById()),
                            mission.status().id(),
                            displayedObjective.type().id(),
                            DashboardPayloadViews.objectiveDetail(displayedObjective),
                            displayedObjective.progress(),
                            displayedObjective.requiredAmount(),
                            mission.objectiveComplete(context.player().getUUID()),
                            mission.automaticCompletion(),
                            mission.expiresAt(),
                            mission.deadlineDurationMillis() / 1000L,
                            mission.hasDeadline() ? Math.max(0L, mission.remainingMillis(now) / 1000L) : 0L,
                            mission.isAssignedTo(context.player().getUUID()),
                            MissionManager.canReview(organization, context.player().getUUID(), mission),
                            MissionManager.canCancel(organization, context.player().getUUID(), mission),
                            MissionManager.canClaimOpenMission(organization, context.player().getUUID(), mission),
                            mission.isAssignedTo(context.player().getUUID())
                                    && mission.status() == MissionStatus.COMPLETED
                                    && mission.hasUnclaimedItemReward(),
                            MissionManager.canReclaimExpiredReward(organization, context.player().getUUID(), mission),
                            (mission.assignmentMode() == MissionAssignmentMode.OPEN
                                    || mission.assignmentMode() == MissionAssignmentMode.COMPETITIVE)
                                    && mission.isAssignedTo(context.player().getUUID())
                                    && mission.status() == MissionStatus.ASSIGNED
                                    && !(displayedObjective.type() == MissionObjectiveType.DELIVER_ITEM
                                    && displayedObjective.progress() > 0)
                    );
                })
                .toList();
    }
}
