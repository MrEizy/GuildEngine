package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.mission.MissionObjectiveType;
import net.zic.guildengine.mission.MissionStatus;
import net.zic.guildengine.network.payload.MissionActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.OrganizationPermission;

import java.util.List;
import java.util.function.Consumer;

public final class MissionsPanel extends UiSurface {

    private final UIFrame frame;
    private final OrganizationDashboardPayload payload;
    private final Consumer<String> selectedMissionChanged;
    private final RenderableElement detailHost;
    private final ScrollableMissionList missionList;

    private String selectedMissionId;

    public MissionsPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            Runnable createMissionAction,
            String initialMissionId,
            Consumer<String> selectedMissionChanged
    ) {
        super(frame, 8, 84, GuildEngineTheme.DASHBOARD_WIDTH - 16, 258,
                GuildEngineTheme.PANEL, GuildEngineTheme.BORDER);
        this.frame = frame;
        this.payload = payload;
        this.selectedMissionChanged = selectedMissionChanged;

        addChild(new UiText(frame, 18, 16, 300, 18, Component.translatable("gui.guildengine.missions.title"), GuildEngineTheme.GOLD, 1.4f));
        if (!payload.featureEnabled(OrganizationDashboardPayload.FEATURE_MISSIONS)) {
            addChild(new UiText(frame, 18, 50, 440, 14,
                    Component.translatable("gui.guildengine.missions.disabled"), GuildEngineTheme.TEXT_MUTED, 0.9f));
            missionList = null;
            detailHost = null;
            return;
        }
        if (!payload.hasOrganization()) {
            addChild(new UiText(frame, 18, 50, 440, 14,
                    Component.translatable("gui.guildengine.missions.no_organization", payload.singularName()), GuildEngineTheme.TEXT_MUTED, 0.9f));
            missionList = null;
            detailHost = null;
            return;
        }

        addChild(new UiText(frame, 18, 39, 390, 12,
                Component.translatable("gui.guildengine.missions.description"), GuildEngineTheme.TEXT_MUTED, 0.84f));
        if (payload.viewerHasPermission(OrganizationPermission.ASSIGN_MISSIONS)) {
            addChild(new UiButton(frame, 505, 17, 111, 23, Component.translatable("gui.guildengine.missions.new"), createMissionAction));
        }

        List<OrganizationDashboardPayload.MissionView> missions = payload.missions();
        selectedMissionId = chooseInitialMission(missions, initialMissionId);
        missionList = new ScrollableMissionList(frame, 18, 60, 221, 184, missions, selectedMissionId, this::selectMission);
        detailHost = new RenderableElement(frame, 0, 0);
        addChild(missionList);
        addChild(detailHost);

        if (!selectedMissionId.isBlank()) selectMission(selectedMissionId);
        else detailHost.addChild(emptyDetail());
    }

    private void selectMission(String missionId) {
        OrganizationDashboardPayload.MissionView mission = findMission(missionId);
        if (mission == null) return;
        selectedMissionId = mission.missionId();
        missionList.setSelectedMission(selectedMissionId);
        selectedMissionChanged.accept(selectedMissionId);
        detailHost.removeChildren();
        detailHost.addChild(detailFor(mission));
    }

    private RenderableElement emptyDetail() {
        UiSurface detail = new UiSurface(frame, 249, 60, 367, 184, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);
        detail.addChild(new UiText(frame, 14, 18, 330, 12,
                Component.translatable("gui.guildengine.missions.empty"), GuildEngineTheme.TEXT_MUTED, 0.86f));
        return detail;
    }

    private RenderableElement detailFor(OrganizationDashboardPayload.MissionView mission) {
        UiSurface detail = new UiSurface(frame, 249, 60, 367, 184, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);
        detail.addChild(new UiText(frame, 14, 11, 235, 15,
                shorten(mission.title(), 32), GuildEngineTheme.GOLD_MUTED, 1.0f));
        detail.addChild(new UiText(frame, 264, 13, 88, 12,
                statusComponent(mission.statusId()), statusColor(mission.statusId()), 0.70f).rightAligned());

        Component assignmentLine = mission.isCompetitiveAssignment()
                ? mission.assignedMemberName().isBlank()
                        ? Component.translatable("gui.guildengine.missions.assignment.competitive", mission.participantCount(), memberName(mission.assignedByName()))
                        : Component.translatable("gui.guildengine.missions.assignment.competitive_winner", memberName(mission.assignedMemberName()), mission.participantCount(), memberName(mission.assignedByName()))
                : mission.isOpenAssignment() && mission.assignedMemberName().isBlank()
                        ? Component.translatable("gui.guildengine.missions.assignment.open", memberName(mission.assignedByName()))
                        : Component.translatable("gui.guildengine.missions.assignment.direct", memberName(mission.assignedMemberName()), memberName(mission.assignedByName()));
        detail.addChild(new UiText(frame, 14, 34, 338, 11,
                assignmentLine, GuildEngineTheme.TEXT_MUTED, 0.70f));

        detail.addChild(new UiText(frame, 14, 51, 338, 11,
                objectiveDetail(mission), GuildEngineTheme.TEXT_PRIMARY, 0.74f));

        Component progressText = progressText(mission);
        detail.addChild(new UiText(frame, 14, 67, 185, 11,
                progressText, mission.objectiveComplete() ? GuildEngineTheme.JADE : GuildEngineTheme.GOLD_MUTED, 0.72f));
        detail.addChild(new UiText(frame, 204, 67, 148, 11,
                deadlineText(mission), mission.isExpired() ? GuildEngineTheme.DANGER : GuildEngineTheme.TEXT_MUTED, 0.68f).rightAligned());

        detail.addChild(new UiText(frame, 14, 88, 338, 20,
                shorten(mission.description().isBlank() ? Component.translatable("gui.guildengine.missions.no_description").getString() : mission.description(), 68),
                GuildEngineTheme.TEXT_MUTED, 0.70f));
        detail.addChild(new UiText(frame, 14, 112, 338, 11,
                Component.translatable("gui.guildengine.missions.reward", mission.rewardText().isBlank()
                        ? Component.translatable("gui.guildengine.missions.no_note")
                        : Component.literal(mission.rewardText())),
                GuildEngineTheme.JADE, 0.70f));
        detail.addChild(new UiText(frame, 14, 127, 338, 11,
                itemRewardText(mission), GuildEngineTheme.JADE, 0.68f));

        if (mission.viewerCanClaimReward()) {
            detail.addChild(new UiButton(frame, 14, 151, 150, 23,
                    Component.translatable("gui.guildengine.missions.claim_reward"), () ->
                    ClientPacketDistributor.sendToServer(MissionActionPayload.claimReward(mission.missionId()))));
        }

        if (mission.viewerCanReclaimReward()) {
            detail.addChild(new UiButton(frame, 14, 151, 190, 23,
                    Component.translatable("gui.guildengine.missions.return_reward"), () ->
                    ClientPacketDistributor.sendToServer(MissionActionPayload.reclaimExpiredReward(mission.missionId()))));
        }

        if (mission.assignedToViewer() && mission.isPendingAcceptance()) {
            detail.addChild(new UiButton(frame, 14, 151, 150, 23, Component.translatable("gui.guildengine.missions.accept"), () ->
                    ClientPacketDistributor.sendToServer(MissionActionPayload.acceptAssigned(mission.missionId()))));
        }

        if (mission.viewerCanClaim() && (mission.isOpenAssignment() || mission.isCompetitiveAssignment())) {
            detail.addChild(new UiButton(frame, 14, 151, 150, 23, Component.translatable("gui.guildengine.missions.accept"), () ->
                    ClientPacketDistributor.sendToServer(MissionActionPayload.claimOpen(mission.missionId()))));
        }

        if (mission.assignedToViewer() && mission.isAssigned()) {
            if (MissionObjectiveType.DELIVER_ITEM.id().equals(mission.objectiveTypeId()) && !mission.objectiveComplete()) {
                detail.addChild(new UiButton(frame, 14, 151, 150, 23,
                        Component.translatable("gui.guildengine.missions.deliver_items"), () ->
                        ClientPacketDistributor.sendToServer(MissionActionPayload.deliverItems(mission.missionId()))));
            } else {
                UiButton submit = new UiButton(frame, 14, 151, 150, 23,
                        Component.translatable(mission.objectiveComplete() ? "gui.guildengine.missions.ready_review" : "gui.guildengine.missions.incomplete"), () ->
                        ClientPacketDistributor.sendToServer(MissionActionPayload.markReady(mission.missionId())));
                submit.setDisabled(!mission.objectiveComplete());
                detail.addChild(submit);
            }
            if (mission.viewerCanAbandon()) {
                UiButton abandon = new UiButton(frame, 171, 151, 86, 23, Component.translatable("gui.guildengine.missions.abandon"), () ->
                        ClientPacketDistributor.sendToServer(MissionActionPayload.abandonOpen(mission.missionId())));
                abandon.setDanger(true);
                detail.addChild(abandon);
            }
        }

        if (mission.viewerCanReview() && mission.isReadyForReview()) {
            detail.addChild(new UiButton(frame, 14, 151, 101, 23, Component.translatable("gui.guildengine.missions.return"), () ->
                    ClientPacketDistributor.sendToServer(MissionActionPayload.returnToMember(mission.missionId()))));
            detail.addChild(new UiButton(frame, 122, 151, 125, 23, Component.translatable("gui.guildengine.missions.approve"), () ->
                    ClientPacketDistributor.sendToServer(MissionActionPayload.approve(mission.missionId()))));
        }

        if (mission.viewerCanCancel() && !mission.isTerminal()) {
            UiButton cancel = new UiButton(frame, 261, 151, 91, 23, Component.translatable("gui.guildengine.cancel"), () ->
                    ClientPacketDistributor.sendToServer(MissionActionPayload.cancel(mission.missionId())));
            cancel.setDanger(true);
            detail.addChild(cancel);
        }
        return detail;
    }

    private static Component memberName(String name) {
        return name.isBlank()
                ? Component.translatable("gui.guildengine.member.unknown")
                : Component.literal(name);
    }

    private static Component objectiveDetail(OrganizationDashboardPayload.MissionView mission) {
        return switch (mission.objectiveTypeId()) {
            case "kill_entity" -> Component.translatable("gui.guildengine.missions.objective.kill_detail", shorten(mission.objectiveDetail(), 40));
            case "gather_item" -> Component.translatable("gui.guildengine.missions.objective.gather_detail", shorten(mission.objectiveDetail(), 40));
            case "deliver_item" -> Component.translatable("gui.guildengine.missions.objective.deliver_detail", shorten(mission.objectiveDetail(), 40));
            case "visit_location" -> Component.translatable("gui.guildengine.missions.objective.visit_detail", shorten(mission.objectiveDetail(), 40));
            default -> Component.translatable("gui.guildengine.missions.objective.freeform_detail");
        };
    }

    private static Component itemRewardText(OrganizationDashboardPayload.MissionView mission) {
        if (mission.itemRewardName().isBlank() || mission.itemRewardCount() <= 0) {
            return Component.translatable("gui.guildengine.missions.item_reward.none");
        }
        if (mission.isExpired()) {
            return mission.unclaimedItemRewardCount() > 0
                    ? Component.translatable("gui.guildengine.missions.item_reward.return_pending", shorten(mission.itemRewardName(), 28), mission.unclaimedItemRewardCount())
                    : Component.translatable("gui.guildengine.missions.item_reward.returned", shorten(mission.itemRewardName(), 28), mission.itemRewardCount());
        }
        if (mission.unclaimedItemRewardCount() <= 0) {
            return Component.translatable("gui.guildengine.missions.item_reward.delivered", shorten(mission.itemRewardName(), 28), mission.itemRewardCount());
        }
        if (mission.statusId().equals(MissionStatus.COMPLETED.id())) {
            return Component.translatable("gui.guildengine.missions.item_reward.claimable", shorten(mission.itemRewardName(), 28), mission.unclaimedItemRewardCount());
        }
        return Component.translatable("gui.guildengine.missions.item_reward.escrowed", shorten(mission.itemRewardName(), 28), mission.itemRewardCount());
    }

    private static Component progressText(OrganizationDashboardPayload.MissionView mission) {
        if (!mission.tracksProgress()) return Component.translatable("gui.guildengine.missions.progress.manual");
        return Component.translatable(
                mission.automaticCompletion() ? "gui.guildengine.missions.progress.auto" : "gui.guildengine.missions.progress",
                mission.objectiveProgress(), mission.objectiveAmount()
        );
    }

    private static Component deadlineText(OrganizationDashboardPayload.MissionView mission) {
        if (!mission.hasDeadline()) return Component.translatable("gui.guildengine.missions.deadline.none");
        if (mission.isExpired()) return Component.translatable("gui.guildengine.missions.deadline.expired");
        if (mission.timerAwaitingAcceptance()) {
            return Component.translatable("gui.guildengine.missions.deadline.starts_on_acceptance",
                    durationText(mission.deadlineDurationSeconds()));
        }
        long seconds = mission.remainingSeconds();
        if (seconds >= 86400) return Component.translatable("gui.guildengine.missions.deadline.days", seconds / 86400);
        if (seconds >= 3600) return Component.translatable("gui.guildengine.missions.deadline.hours", seconds / 3600);
        return Component.translatable("gui.guildengine.missions.deadline.minutes", Math.max(1, seconds / 60));
    }

    private static Component durationText(long seconds) {
        if (seconds >= 86400) return Component.translatable("gui.guildengine.missions.duration.days", seconds / 86400);
        if (seconds >= 3600) return Component.translatable("gui.guildengine.missions.duration.hours", seconds / 3600);
        return Component.translatable("gui.guildengine.missions.duration.minutes", Math.max(1, seconds / 60));
    }

    private static Component statusComponent(String statusId) {
        return Component.translatable("gui.guildengine.mission.status." + statusId);
    }

    private OrganizationDashboardPayload.MissionView findMission(String missionId) {
        return payload.missions().stream().filter(mission -> mission.missionId().equals(missionId)).findFirst().orElse(null);
    }

    private static String chooseInitialMission(List<OrganizationDashboardPayload.MissionView> missions, String requestedMissionId) {
        if (requestedMissionId != null && missions.stream().anyMatch(mission -> mission.missionId().equals(requestedMissionId))) {
            return requestedMissionId;
        }
        return missions.isEmpty() ? "" : missions.getFirst().missionId();
    }

    private static int statusColor(String statusId) {
        if (MissionStatus.OPEN.id().equals(statusId) || MissionStatus.COMPLETED.id().equals(statusId)) return GuildEngineTheme.JADE;
        if (MissionStatus.READY_FOR_REVIEW.id().equals(statusId)) return GuildEngineTheme.GOLD;
        if (MissionStatus.EXPIRED.id().equals(statusId) || MissionStatus.CANCELLED.id().equals(statusId)) return GuildEngineTheme.DANGER;
        return GuildEngineTheme.TEXT_MUTED;
    }

    private static String shorten(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength - 2) + "..";
    }
}
