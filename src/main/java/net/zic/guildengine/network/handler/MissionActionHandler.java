package net.zic.guildengine.network.handler;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.zic.guildengine.features.mission.MissionManager;
import net.zic.guildengine.network.OrganizationDashboardSync;
import net.zic.guildengine.network.payload.MissionActionPayload;
import net.zic.guildengine.organization.OrganizationManager;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import static net.zic.guildengine.network.handler.ServerPayloadSupport.notice;
import static net.zic.guildengine.network.handler.ServerPayloadSupport.parseUuid;
import static net.zic.guildengine.network.handler.ServerPayloadSupport.singular;

public final class MissionActionHandler {

    private MissionActionHandler() {
    }

    public static void handleMissionAction(
            MissionActionPayload payload,
            IPayloadContext context
    ) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }

        MinecraftServer server = player.level().getServer();
        OrganizationManager organizationManager = OrganizationManager.get(server);
        MissionManager missionManager = MissionManager.get(server);
        Set<UUID> affectedPlayers = new LinkedHashSet<>();

        organizationManager.findOrganizationForPlayer(player.getUUID())
                .ifPresent(organization ->
                        OrganizationDashboardSync.addOrganizationMembers(affectedPlayers, organization)
                );
        affectedPlayers.add(player.getUUID());

        switch (payload.action()) {
            case MissionActionPayload.CREATE ->
                    createDirectMission(player, missionManager, payload);

            case MissionActionPayload.CREATE_OPEN ->
                    createOpenMission(player, missionManager, payload);

            case MissionActionPayload.CREATE_COMPETITIVE ->
                    createCompetitiveMission(player, missionManager, payload);

            case MissionActionPayload.ACCEPT_ASSIGNED ->
                    acceptAssignedMission(player, missionManager, payload.missionId());

            case MissionActionPayload.CLAIM_OPEN ->
                    claimOpenMission(player, missionManager, payload.missionId());

            case MissionActionPayload.ABANDON_OPEN ->
                    abandonOpenMission(player, missionManager, payload.missionId());

            case MissionActionPayload.MARK_READY ->
                    markMissionReady(player, missionManager, payload.missionId());

            case MissionActionPayload.DELIVER_ITEMS ->
                    deliverMissionItems(player, missionManager, payload.missionId());

            case MissionActionPayload.CLAIM_REWARD ->
                    claimMissionReward(player, missionManager, payload.missionId());

            case MissionActionPayload.RECLAIM_EXPIRED_REWARD ->
                    reclaimExpiredMissionReward(player, missionManager, payload.missionId());

            case MissionActionPayload.APPROVE ->
                    approveMission(player, missionManager, payload.missionId());

            case MissionActionPayload.RETURN_TO_MEMBER ->
                    returnMission(player, missionManager, payload.missionId());

            case MissionActionPayload.CANCEL ->
                    cancelMission(player, missionManager, payload.missionId());

            default -> notice(player, "message.guildengine.mission.unknown_action");
        }

        organizationManager.findOrganizationForPlayer(player.getUUID())
                .ifPresent(organization ->
                        OrganizationDashboardSync.addOrganizationMembers(affectedPlayers, organization)
                );

        OrganizationDashboardSync.silentlyRefreshOnlinePlayers(server, affectedPlayers);
    }

    private static void createDirectMission(
            ServerPlayer sender,
            MissionManager manager,
            MissionActionPayload payload
    ) {
        UUID assignedMemberId = parseUuid(sender, payload.targetMemberId());

        if (assignedMemberId == null) {
            return;
        }

        MissionManager.CreateStatus status = manager.createDirectMission(
                sender,
                assignedMemberId,
                payload.title(),
                payload.description(),
                payload.rewardText(),
                payload.objectiveTypeId(),
                payload.objectiveTargetId(),
                payload.objectiveAmount(),
                payload.deadlineMinutes(),
                payload.automaticCompletion(),
                payload.itemRewardSource(),
                payload.itemRewardSlot(),
                payload.itemRewardAmount()
        );

        handleMissionCreationStatus(sender, status, "message.guildengine.mission.assigned");
    }

    private static void createOpenMission(
            ServerPlayer sender,
            MissionManager manager,
            MissionActionPayload payload
    ) {
        MissionManager.CreateStatus status = manager.createOpenMission(
                sender,
                payload.title(),
                payload.description(),
                payload.rewardText(),
                payload.objectiveTypeId(),
                payload.objectiveTargetId(),
                payload.objectiveAmount(),
                payload.deadlineMinutes(),
                payload.automaticCompletion(),
                payload.itemRewardSource(),
                payload.itemRewardSlot(),
                payload.itemRewardAmount(),
                payload.targetRoleId()
        );

        handleMissionCreationStatus(sender, status, "message.guildengine.mission.posted");
    }

    private static void createCompetitiveMission(
            ServerPlayer sender,
            MissionManager manager,
            MissionActionPayload payload
    ) {
        MissionManager.CreateStatus status = manager.createCompetitiveMission(
                sender,
                payload.title(),
                payload.description(),
                payload.rewardText(),
                payload.objectiveTypeId(),
                payload.objectiveTargetId(),
                payload.objectiveAmount(),
                payload.deadlineMinutes(),
                payload.automaticCompletion(),
                payload.itemRewardSource(),
                payload.itemRewardSlot(),
                payload.itemRewardAmount(),
                payload.targetRoleId()
        );

        handleMissionCreationStatus(sender, status, "message.guildengine.mission.competitive_posted");
    }

    private static void acceptAssignedMission(
            ServerPlayer sender,
            MissionManager manager,
            String missionId
    ) {
        UUID id = parseUuid(sender, missionId);
        if (id == null) {
            return;
        }
        switch (manager.acceptAssignedMission(sender.getUUID(), id)) {
            case SUCCESS -> notice(sender, "message.guildengine.mission.accepted");
            case MISSION_NOT_FOUND -> notice(sender, "message.guildengine.mission.not_found");
            case NO_PERMISSION -> notice(sender, "message.guildengine.mission.assignee_only_accept");
            case INVALID_STATE -> notice(sender, "message.guildengine.mission.accept_invalid");
            case OBJECTIVE_INCOMPLETE -> notice(sender, "message.guildengine.mission.objective_incomplete");
            case MEMBER_MISSION_LIMIT -> notice(sender, "message.guildengine.mission.member_limit");
            case REWARD_NOT_AVAILABLE, REWARD_REFUND_NO_SPACE -> notice(sender, "message.guildengine.mission.reward_not_available");
        }
    }

    private static void handleMissionCreationStatus(
            ServerPlayer sender,
            MissionManager.CreateStatus status,
            String successMessageKey
    ) {
        switch (status) {
            case SUCCESS -> notice(sender, successMessageKey);
            case FEATURE_DISABLED -> notice(sender, "message.guildengine.mission.disabled");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.mission.no_create_permission");
            case TARGET_NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.member.not_found");
            case CANNOT_ASSIGN_TO_TARGET -> notice(sender, "message.guildengine.mission.lower_rank_only");
            case CANNOT_ASSIGN_TO_ROLE -> notice(sender, "message.guildengine.mission.lower_rank_role_only");
            case INVALID_TITLE -> notice(sender, "message.guildengine.mission.invalid_title");
            case INVALID_DESCRIPTION -> notice(sender, "message.guildengine.mission.invalid_description");
            case INVALID_REWARD -> notice(sender, "message.guildengine.mission.invalid_reward");
            case INVALID_OBJECTIVE -> notice(sender, "message.guildengine.mission.invalid_objective");
            case INVALID_OBJECTIVE_TARGET -> notice(sender, "message.guildengine.mission.invalid_objective_target");
            case INVALID_OBJECTIVE_AMOUNT -> notice(sender, "message.guildengine.mission.invalid_objective_amount");
            case INVALID_DEADLINE -> notice(sender, "message.guildengine.mission.invalid_deadline");
            case AUTOMATIC_COMPLETION_DISABLED -> notice(sender, "message.guildengine.mission.auto_completion_disabled");
            case INVALID_AUTOMATIC_COMPLETION -> notice(sender, "message.guildengine.mission.invalid_auto_completion");
            case ITEM_REWARDS_DISABLED -> notice(sender, "message.guildengine.mission.item_rewards_disabled");
            case INVALID_REWARD_SOURCE -> notice(sender, "message.guildengine.mission.invalid_reward_source");
            case INVALID_ITEM_REWARD_AMOUNT -> notice(sender, "message.guildengine.mission.invalid_item_reward_amount");
            case REWARD_STACK_UNAVAILABLE -> notice(sender, "message.guildengine.mission.reward_stack_unavailable");
            case NO_REWARD_PERMISSION -> notice(sender, "message.guildengine.mission.no_reward_permission");
            case ORGANIZATION_MISSION_LIMIT -> notice(sender, "message.guildengine.mission.organization_limit");
            case MEMBER_MISSION_LIMIT -> notice(sender, "message.guildengine.mission.member_limit");
        }
    }

    private static void claimOpenMission(
            ServerPlayer sender,
            MissionManager manager,
            String missionId
    ) {
        UUID id = parseUuid(sender, missionId);

        if (id == null) {
            return;
        }

        switch (manager.claimOpenMission(sender.getUUID(), id)) {
            case SUCCESS -> notice(sender, "message.guildengine.mission.accepted");
            case MISSION_NOT_FOUND -> notice(sender, "message.guildengine.mission.not_found");
            case NO_PERMISSION -> notice(sender, "message.guildengine.mission.not_eligible");
            case INVALID_STATE -> notice(sender, "message.guildengine.mission.already_claimed");
            case OBJECTIVE_INCOMPLETE -> notice(sender, "message.guildengine.mission.objective_incomplete");
            case MEMBER_MISSION_LIMIT -> notice(sender, "message.guildengine.mission.member_limit");
            case REWARD_NOT_AVAILABLE, REWARD_REFUND_NO_SPACE -> notice(sender, "message.guildengine.mission.reward_not_available");
        }
    }

    private static void abandonOpenMission(
            ServerPlayer sender,
            MissionManager manager,
            String missionId
    ) {
        UUID id = parseUuid(sender, missionId);

        if (id == null) {
            return;
        }

        switch (manager.abandonOpenMission(sender.getUUID(), id)) {
            case SUCCESS -> notice(sender, "message.guildengine.mission.returned_board");
            case MISSION_NOT_FOUND -> notice(sender, "message.guildengine.mission.not_found");
            case NO_PERMISSION -> notice(sender, "message.guildengine.mission.claimant_only");
            case INVALID_STATE -> notice(sender, "message.guildengine.mission.abandon_invalid");
            case OBJECTIVE_INCOMPLETE -> notice(sender, "message.guildengine.mission.objective_incomplete");
            case MEMBER_MISSION_LIMIT -> notice(sender, "message.guildengine.mission.member_limit");
            case REWARD_NOT_AVAILABLE, REWARD_REFUND_NO_SPACE -> notice(sender, "message.guildengine.mission.reward_not_available");
        }
    }

    private static void markMissionReady(
            ServerPlayer sender,
            MissionManager manager,
            String missionId
    ) {
        UUID id = parseUuid(sender, missionId);

        if (id == null) {
            return;
        }

        switch (manager.markReadyForReview(sender.getUUID(), id)) {
            case SUCCESS -> notice(sender, "message.guildengine.mission.submitted");
            case MISSION_NOT_FOUND -> notice(sender, "message.guildengine.mission.not_found");
            case NO_PERMISSION -> notice(sender, "message.guildengine.mission.assignee_only_submit");
            case INVALID_STATE -> notice(sender, "message.guildengine.mission.submit_invalid");
            case OBJECTIVE_INCOMPLETE -> notice(sender, "message.guildengine.mission.complete_objective_first");
            case MEMBER_MISSION_LIMIT -> notice(sender, "message.guildengine.mission.member_limit");
            case REWARD_NOT_AVAILABLE, REWARD_REFUND_NO_SPACE -> notice(sender, "message.guildengine.mission.reward_not_available");
        }
    }

    private static void deliverMissionItems(
            ServerPlayer sender,
            MissionManager manager,
            String missionId
    ) {
        UUID id = parseUuid(sender, missionId);

        if (id == null) {
            return;
        }

        switch (manager.deliverItems(sender, id)) {
            case SUCCESS -> notice(sender, "message.guildengine.mission.items_delivered");
            case MISSION_NOT_FOUND -> notice(sender, "message.guildengine.mission.not_found");
            case NO_PERMISSION -> notice(sender, "message.guildengine.mission.delivery_assignee_only");
            case INVALID_STATE -> notice(sender, "message.guildengine.mission.delivery_invalid");
            case INSUFFICIENT_ITEMS -> notice(sender, "message.guildengine.mission.delivery_insufficient");
        }
    }

    private static void claimMissionReward(
            ServerPlayer sender,
            MissionManager manager,
            String missionId
    ) {
        UUID id = parseUuid(sender, missionId);

        if (id == null) {
            return;
        }

        switch (manager.claimItemReward(sender, id)) {
            case SUCCESS -> notice(sender, "message.guildengine.mission.item_reward_claimed");
            case PARTIAL_SUCCESS -> notice(sender, "message.guildengine.mission.item_reward_partial");
            case MISSION_NOT_FOUND -> notice(sender, "message.guildengine.mission.not_found");
            case NO_PERMISSION -> notice(sender, "message.guildengine.mission.reward_assignee_only");
            case INVALID_STATE -> notice(sender, "message.guildengine.mission.reward_not_available");
            case INVENTORY_FULL -> notice(sender, "message.guildengine.mission.reward_inventory_full");
        }
    }

    private static void reclaimExpiredMissionReward(
            ServerPlayer sender,
            MissionManager manager,
            String missionId
    ) {
        UUID id = parseUuid(sender, missionId);

        if (id == null) {
            return;
        }

        switch (manager.reclaimExpiredReward(sender.getUUID(), id)) {
            case SUCCESS -> notice(sender, "message.guildengine.mission.reward_returned_treasury");
            case MISSION_NOT_FOUND -> notice(sender, "message.guildengine.mission.not_found");
            case NO_PERMISSION -> notice(sender, "message.guildengine.mission.no_reward_reclaim_permission");
            case REWARD_NOT_AVAILABLE, INVALID_STATE -> notice(sender, "message.guildengine.mission.reward_not_available");
            case REWARD_REFUND_NO_SPACE -> notice(sender, "message.guildengine.mission.reward_refund_no_space");
            case OBJECTIVE_INCOMPLETE -> notice(sender, "message.guildengine.mission.objective_incomplete");
            case MEMBER_MISSION_LIMIT -> notice(sender, "message.guildengine.mission.member_limit");
        }
    }

    private static void approveMission(
            ServerPlayer sender,
            MissionManager manager,
            String missionId
    ) {
        UUID id = parseUuid(sender, missionId);

        if (id == null) {
            return;
        }

        switch (manager.approveCompletion(sender, id)) {
            case SUCCESS -> notice(sender, "message.guildengine.mission.approved");
            case MISSION_NOT_FOUND -> notice(sender, "message.guildengine.mission.not_found");
            case NO_PERMISSION -> notice(sender, "message.guildengine.mission.no_approve_permission");
            case INVALID_STATE -> notice(sender, "message.guildengine.mission.approve_invalid");
            case OBJECTIVE_INCOMPLETE -> notice(sender, "message.guildengine.mission.objective_incomplete");
            case MEMBER_MISSION_LIMIT -> notice(sender, "message.guildengine.mission.member_limit");
            case REWARD_NOT_AVAILABLE, REWARD_REFUND_NO_SPACE -> notice(sender, "message.guildengine.mission.reward_not_available");
        }
    }

    private static void returnMission(
            ServerPlayer sender,
            MissionManager manager,
            String missionId
    ) {
        UUID id = parseUuid(sender, missionId);

        if (id == null) {
            return;
        }

        switch (manager.returnToMember(sender.getUUID(), id)) {
            case SUCCESS -> notice(sender, "message.guildengine.mission.returned_member");
            case MISSION_NOT_FOUND -> notice(sender, "message.guildengine.mission.not_found");
            case NO_PERMISSION -> notice(sender, "message.guildengine.mission.no_review_permission");
            case INVALID_STATE -> notice(sender, "message.guildengine.mission.return_invalid");
            case OBJECTIVE_INCOMPLETE -> notice(sender, "message.guildengine.mission.objective_incomplete");
            case MEMBER_MISSION_LIMIT -> notice(sender, "message.guildengine.mission.member_limit");
            case REWARD_NOT_AVAILABLE, REWARD_REFUND_NO_SPACE -> notice(sender, "message.guildengine.mission.reward_not_available");
        }
    }

    private static void cancelMission(
            ServerPlayer sender,
            MissionManager manager,
            String missionId
    ) {
        UUID id = parseUuid(sender, missionId);

        if (id == null) {
            return;
        }

        MissionManager.CancellationResult result =
                manager.cancelMission(sender.getUUID(), id);

        switch (result.status()) {
            case SUCCESS -> {
                notice(sender, "message.guildengine.mission.cancelled");

                if (result.assignedMemberId() != null
                        && !result.assignedMemberId().equals(sender.getUUID())) {
                    ServerPlayer assignee = sender.level().getServer()
                            .getPlayerList()
                            .getPlayer(result.assignedMemberId());

                    if (assignee != null) {
                        notice(
                                assignee,
                                "message.guildengine.mission.cancelled_for_assignee", result.missionTitle()
                        );
                    }
                }
            }
            case MISSION_NOT_FOUND -> notice(sender, "message.guildengine.mission.not_found");
            case NO_PERMISSION -> notice(sender, "message.guildengine.mission.no_cancel_permission");
            case INVALID_STATE -> notice(sender, "message.guildengine.mission.already_finished");
            case OBJECTIVE_INCOMPLETE -> notice(sender, "message.guildengine.mission.objective_incomplete");
            case MEMBER_MISSION_LIMIT -> notice(sender, "message.guildengine.mission.member_limit");
            case REWARD_NOT_AVAILABLE -> notice(sender, "message.guildengine.mission.reward_not_available");
            case REWARD_REFUND_NO_SPACE -> notice(sender, "message.guildengine.mission.reward_refund_no_space");
        }
    }
}
