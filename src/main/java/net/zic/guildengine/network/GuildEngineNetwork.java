package net.zic.guildengine.network;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.zic.guildengine.Config;
import net.zic.guildengine.alliance.AllianceManager;
import net.zic.guildengine.chat.OrganizationChatService;
import net.zic.guildengine.emblem.OrganizationEmblem;
import net.zic.guildengine.mission.MissionManager;
import net.zic.guildengine.network.payload.MissionActionPayload;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.network.payload.OpenTerritoryFlagDashboardPayload;
import net.zic.guildengine.network.payload.RequestOrganizationDashboardPayload;
import net.zic.guildengine.network.payload.TerritoryMapRequestPayload;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationManager;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.RecruitmentMode;
import net.zic.guildengine.territory.TerritoryManager;
import net.zic.guildengine.treasury.TreasuryManager;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class GuildEngineNetwork {

    private GuildEngineNetwork() {
    }

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playToServer(
                RequestOrganizationDashboardPayload.TYPE,
                RequestOrganizationDashboardPayload.STREAM_CODEC,
                GuildEngineNetwork::handleDashboardRequest
        );

        registrar.playToServer(
                DashboardActionPayload.TYPE,
                DashboardActionPayload.STREAM_CODEC,
                GuildEngineNetwork::handleDashboardAction
        );

        registrar.playToServer(
                TerritoryMapRequestPayload.TYPE,
                TerritoryMapRequestPayload.STREAM_CODEC,
                GuildEngineNetwork::handleTerritoryMapRequest
        );

        registrar.playToServer(
                MissionActionPayload.TYPE,
                MissionActionPayload.STREAM_CODEC,
                GuildEngineNetwork::handleMissionAction
        );

        registrar.playToClient(
                OrganizationDashboardPayload.TYPE,
                OrganizationDashboardPayload.STREAM_CODEC
        );

        registrar.playToClient(
                OpenTerritoryFlagDashboardPayload.TYPE,
                OpenTerritoryFlagDashboardPayload.STREAM_CODEC
        );
    }


    private static void handleDashboardRequest(
            RequestOrganizationDashboardPayload payload,
            IPayloadContext context
    ) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }

        if (payload.requestsScreenOpen()) {
            OrganizationDashboardSync.openFor(
                    player,
                    normalizeInitialPanelId(payload.initialPanelId())
            );
            return;
        }


        OrganizationDashboardSync.silentlyRefresh(player);
    }

    private static String normalizeInitialPanelId(String requestedPanelId) {
        if (requestedPanelId == null) {
            return "dashboard";
        }

        return switch (requestedPanelId) {
            case "dashboard", "members", "recruit", "invitations", "roles",
                    "emblem", "chat", "treasury", "missions", "alliances",
                    "territory", "settings" -> requestedPanelId;
            default -> "dashboard";
        };
    }

    private static void handleTerritoryMapRequest(
            TerritoryMapRequestPayload payload,
            IPayloadContext context
    ) {
        if (context.player() instanceof ServerPlayer player) {
            OrganizationDashboardSync.silentlyRefreshTerritoryMap(
                    player,
                    payload.centerChunkX(),
                    payload.centerChunkZ(),
                    payload.radius()
            );
        }
    }

    private static void handleDashboardAction(
            DashboardActionPayload payload,
            IPayloadContext context
    ) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }

        MinecraftServer server = player.level().getServer();
        OrganizationManager manager = OrganizationManager.get(server);
        AllianceManager allianceManager = AllianceManager.get(server);
        TerritoryManager territoryManager = TerritoryManager.get(server);
        TreasuryManager treasuryManager = TreasuryManager.get(server);


        Set<UUID> affectedPlayers = new LinkedHashSet<>();
        collectAffectedPlayers(affectedPlayers, player, manager, payload);
        collectAllianceAffectedPlayers(affectedPlayers, player, manager, allianceManager, payload);

        switch (payload.action()) {
            case DashboardActionPayload.ACCEPT_INVITATION ->
                    acceptInvitation(player, manager, payload.targetId());

            case DashboardActionPayload.DECLINE_INVITATION ->
                    declineInvitation(player, manager, payload.targetId());

            case DashboardActionPayload.JOIN_OPEN_ORGANIZATION ->
                    joinOpenOrganization(player, manager, payload.targetId());

            case DashboardActionPayload.INVITE_PLAYER ->
                    invitePlayer(player, manager, payload.targetId());

            case DashboardActionPayload.CANCEL_INVITATION ->
                    cancelInvitation(player, manager, payload.targetId());

            case DashboardActionPayload.KICK_MEMBER ->
                    kickMember(player, manager, payload.targetId());

            case DashboardActionPayload.SET_MEMBER_ROLE ->
                    setMemberRole(player, manager, payload.targetId(), payload.value());

            case DashboardActionPayload.SET_ROLE_PERMISSION ->
                    setRolePermission(
                            player,
                            manager,
                            payload.targetId(),
                            payload.value(),
                            payload.enabled()
                    );

            case DashboardActionPayload.SET_FRIENDLY_FIRE ->
                    setFriendlyFire(player, manager, payload.enabled());

            case DashboardActionPayload.SET_RECRUITMENT_MODE ->
                    setRecruitmentMode(player, manager, payload.value());

            case DashboardActionPayload.SET_MEMBER_LIMIT ->
                    setMemberLimit(player, manager, payload.value());

            case DashboardActionPayload.LEAVE_ORGANIZATION ->
                    leaveOrganization(player, manager);

            case DashboardActionPayload.DISBAND_ORGANIZATION ->
                    disbandOrganization(player, manager);

            case DashboardActionPayload.CREATE_ORGANIZATION ->
                    createOrganization(player, manager, payload.value(), payload.targetId());

            case DashboardActionPayload.RENAME_ORGANIZATION ->
                    renameOrganization(player, manager, payload.value());

            case DashboardActionPayload.SET_LEADER_TITLE ->
                    setLeaderTitle(player, manager, payload.value());

            case DashboardActionPayload.SET_MOTTO ->
                    setMotto(player, manager, payload.value());

            case DashboardActionPayload.SEND_CHAT_MESSAGE ->
                    sendChatMessage(player, manager, payload.value());

            case DashboardActionPayload.CREATE_ROLE ->
                    createRole(player, manager, payload.value());

            case DashboardActionPayload.RENAME_ROLE ->
                    renameRole(player, manager, payload.targetId(), payload.value());

            case DashboardActionPayload.DELETE_ROLE ->
                    deleteRole(player, manager, payload.targetId());

            case DashboardActionPayload.PROPOSE_ALLIANCE ->
                    proposeAlliance(player, allianceManager, payload.targetId());

            case DashboardActionPayload.ACCEPT_ALLIANCE_REQUEST ->
                    acceptAllianceRequest(player, allianceManager, payload.targetId());

            case DashboardActionPayload.DECLINE_ALLIANCE_REQUEST ->
                    declineAllianceRequest(player, allianceManager, payload.targetId());

            case DashboardActionPayload.CANCEL_ALLIANCE_REQUEST ->
                    cancelAllianceRequest(player, allianceManager, payload.targetId());

            case DashboardActionPayload.END_ALLIANCE ->
                    endAlliance(player, allianceManager, payload.targetId());

            case DashboardActionPayload.UPGRADE_TERRITORY_ANCHOR ->
                    upgradeTerritoryAnchor(player, territoryManager, payload.targetId());

            case DashboardActionPayload.RENAME_TERRITORY_ANCHOR ->
                    renameTerritoryAnchor(player, territoryManager, payload.targetId(), payload.value());

            case DashboardActionPayload.SET_EMBLEM ->
                    setEmblem(player, manager, payload.value());

            case DashboardActionPayload.DEPOSIT_TREASURY_STACK ->
                    depositTreasuryStack(player, treasuryManager, payload.targetId());

            case DashboardActionPayload.WITHDRAW_TREASURY_STACK ->
                    withdrawTreasuryStack(player, treasuryManager, payload.targetId());

            default -> player.sendSystemMessage(
                    Component.translatable("message.guildengine.dashboard.unknown_action")
            );
        }

        collectAffectedPlayers(affectedPlayers, player, manager, payload);
        collectAllianceAffectedPlayers(affectedPlayers, player, manager, allianceManager, payload);
        OrganizationDashboardSync.silentlyRefreshOnlinePlayers(server, affectedPlayers);
    }

    private static void handleMissionAction(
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
                payload.itemRewardAmount()
        );

        handleMissionCreationStatus(sender, status, "message.guildengine.mission.posted");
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


    private static void proposeAlliance(
            ServerPlayer sender,
            AllianceManager manager,
            String organizationId
    ) {
        UUID id = parseUuid(sender, organizationId);

        if (id == null) {
            return;
        }

        handleAllianceStatus(
                sender,
                manager.proposeAlliance(sender.getUUID(), id),
                "message.guildengine.alliance.proposal_sent"
        );
    }

    private static void acceptAllianceRequest(
            ServerPlayer sender,
            AllianceManager manager,
            String requestId
    ) {
        UUID id = parseUuid(sender, requestId);

        if (id == null) {
            return;
        }

        handleAllianceStatus(
                sender,
                manager.acceptRequest(sender.getUUID(), id),
                "message.guildengine.alliance.formed"
        );
    }

    private static void declineAllianceRequest(
            ServerPlayer sender,
            AllianceManager manager,
            String requestId
    ) {
        UUID id = parseUuid(sender, requestId);

        if (id == null) {
            return;
        }

        handleAllianceStatus(
                sender,
                manager.declineRequest(sender.getUUID(), id),
                "message.guildengine.alliance.declined"
        );
    }

    private static void cancelAllianceRequest(
            ServerPlayer sender,
            AllianceManager manager,
            String requestId
    ) {
        UUID id = parseUuid(sender, requestId);

        if (id == null) {
            return;
        }

        handleAllianceStatus(
                sender,
                manager.cancelRequest(sender.getUUID(), id),
                "message.guildengine.alliance.withdrawn"
        );
    }

    private static void endAlliance(
            ServerPlayer sender,
            AllianceManager manager,
            String allianceId
    ) {
        UUID id = parseUuid(sender, allianceId);

        if (id == null) {
            return;
        }

        handleAllianceStatus(
                sender,
                manager.endAlliance(sender.getUUID(), id),
                "message.guildengine.alliance.ended"
        );
    }


    private static void upgradeTerritoryAnchor(
            ServerPlayer sender,
            TerritoryManager manager,
            String anchorId
    ) {
        UUID id = parseUuid(sender, anchorId);

        if (id == null) {
            return;
        }

        switch (manager.upgradeAnchor(sender, id)) {
            case SUCCESS -> notice(sender, "message.guildengine.territory.upgraded");
            case FEATURE_DISABLED -> notice(sender, "message.guildengine.territory.disabled");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.territory.no_upgrade_permission");
            case ANCHOR_NOT_FOUND -> notice(sender, "message.guildengine.territory.not_found");
            case NOT_OWNED -> notice(sender, "message.guildengine.territory.upgrade_own_only", singular());
            case MAXIMUM_TIER -> notice(sender, "message.guildengine.territory.max_tier");
            case OVERLAPS_FOREIGN_TERRITORY -> notice(sender, "message.guildengine.territory.foreign_overlap", singular());
        }
    }

    private static void renameTerritoryAnchor(
            ServerPlayer sender,
            TerritoryManager manager,
            String anchorId,
            String displayName
    ) {
        UUID id = parseUuid(sender, anchorId);

        if (id == null) {
            return;
        }

        switch (manager.renameAnchor(sender, id, displayName)) {
            case SUCCESS -> notice(sender, "message.guildengine.territory.renamed", displayName.strip());
            case FEATURE_DISABLED -> notice(sender, "message.guildengine.territory.disabled");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.territory.no_rename_permission");
            case ANCHOR_NOT_FOUND -> notice(sender, "message.guildengine.territory.not_found");
            case NOT_OWNED -> notice(sender, "message.guildengine.territory.rename_own_only", singular());
            case INVALID_NAME -> notice(sender, "message.guildengine.territory.invalid_name");
            case NO_CHANGE -> notice(sender, "message.guildengine.territory.no_change");
        }
    }

    private static void setEmblem(
            ServerPlayer sender,
            OrganizationManager manager,
            String encodedEmblem
    ) {
        Optional<OrganizationEmblem> parsed = OrganizationEmblem.fromWire(encodedEmblem);

        if (parsed.isEmpty()) {
            notice(sender, "message.guildengine.emblem.invalid");
            return;
        }

        switch (manager.setEmblem(sender.getUUID(), parsed.get())) {
            case SUCCESS -> notice(sender, "message.guildengine.emblem.updated");
            case FEATURE_DISABLED -> notice(sender, "message.guildengine.emblem.disabled");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.emblem.no_permission");
            case NO_CHANGE -> notice(sender, "message.guildengine.emblem.no_change");
        }
    }

    private static void depositTreasuryStack(
            ServerPlayer sender,
            TreasuryManager manager,
            String slotValue
    ) {
        Integer slot = parseSlot(sender, slotValue);

        if (slot == null) {
            return;
        }

        switch (manager.depositInventoryStack(sender, slot)) {
            case SUCCESS -> notice(sender, Component.translatable("message.guildengine.treasury.deposited"));
            case FEATURE_DISABLED -> notice(sender, Component.translatable("message.guildengine.treasury.disabled"));
            case NOT_IN_ORGANIZATION -> notice(sender, Component.translatable(
                    "message.guildengine.not_in_organization",
                    singular()
            ));
            case NO_PERMISSION -> notice(sender, Component.translatable("message.guildengine.treasury.no_deposit_permission"));
            case INVALID_SLOT, EMPTY_STACK -> notice(sender, Component.translatable("message.guildengine.treasury.no_stack"));
            case TREASURY_FULL -> notice(sender, Component.translatable("message.guildengine.treasury.full"));
            case PLAYER_INVENTORY_FULL -> notice(sender, Component.translatable("message.guildengine.treasury.inventory_full"));
        }
    }

    private static void withdrawTreasuryStack(
            ServerPlayer sender,
            TreasuryManager manager,
            String slotValue
    ) {
        Integer slot = parseSlot(sender, slotValue);

        if (slot == null) {
            return;
        }

        switch (manager.withdrawTreasuryStack(sender, slot)) {
            case SUCCESS -> notice(sender, Component.translatable("message.guildengine.treasury.withdrawn"));
            case FEATURE_DISABLED -> notice(sender, Component.translatable("message.guildengine.treasury.disabled"));
            case NOT_IN_ORGANIZATION -> notice(sender, Component.translatable(
                    "message.guildengine.not_in_organization",
                    singular()
            ));
            case NO_PERMISSION -> notice(sender, Component.translatable("message.guildengine.treasury.no_withdraw_permission"));
            case INVALID_SLOT, EMPTY_STACK -> notice(sender, Component.translatable("message.guildengine.treasury.no_stack"));
            case TREASURY_FULL -> notice(sender, Component.translatable("message.guildengine.treasury.full"));
            case PLAYER_INVENTORY_FULL -> notice(sender, Component.translatable("message.guildengine.treasury.inventory_full"));
        }
    }

    private static void handleAllianceStatus(
            ServerPlayer sender,
            AllianceManager.ActionStatus status,
            String successMessageKey
    ) {
        switch (status) {
            case SUCCESS -> notice(sender, successMessageKey);
            case FEATURE_DISABLED -> notice(sender, "message.guildengine.alliance.disabled");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.alliance.no_permission");
            case ORGANIZATION_NOT_FOUND -> notice(sender, "message.guildengine.organization.not_found");
            case CANNOT_TARGET_SELF -> notice(sender, "message.guildengine.alliance.self_target");
            case ALREADY_ALLIED -> notice(sender, "message.guildengine.alliance.already_allied");
            case REQUEST_ALREADY_EXISTS -> notice(sender, "message.guildengine.alliance.request_exists");
            case REQUEST_NOT_FOUND -> notice(sender, "message.guildengine.alliance.request_not_found");
            case ALLIANCE_NOT_FOUND -> notice(sender, "message.guildengine.alliance.not_found");
        }
    }

    private static void collectAllianceAffectedPlayers(
            Set<UUID> targets,
            ServerPlayer actor,
            OrganizationManager organizationManager,
            AllianceManager allianceManager,
            DashboardActionPayload action
    ) {
        Optional<Organization> actorOrganization =
                organizationManager.findOrganizationForPlayer(actor.getUUID());

        if (actorOrganization.isEmpty()) {
            return;
        }

        Organization organization = actorOrganization.get();
        UUID targetId = tryParseUuid(action.targetId());

        switch (action.action()) {
            case DashboardActionPayload.PROPOSE_ALLIANCE -> {
                if (targetId != null) {
                    addOrganizationMembersById(targets, organizationManager, targetId);
                }
            }

            case DashboardActionPayload.ACCEPT_ALLIANCE_REQUEST,
                 DashboardActionPayload.DECLINE_ALLIANCE_REQUEST,
                 DashboardActionPayload.CANCEL_ALLIANCE_REQUEST -> {
                if (targetId != null) {
                    allianceManager.findRequest(targetId).ifPresent(request -> {
                        addOrganizationMembersById(
                                targets,
                                organizationManager,
                                request.senderOrganizationId()
                        );
                        addOrganizationMembersById(
                                targets,
                                organizationManager,
                                request.targetOrganizationId()
                        );
                    });
                }
            }

            case DashboardActionPayload.END_ALLIANCE -> {
                if (targetId != null) {
                    allianceManager.findAlliance(targetId).ifPresent(alliance -> {
                        addOrganizationMembersById(
                                targets,
                                organizationManager,
                                alliance.firstOrganizationId()
                        );
                        addOrganizationMembersById(
                                targets,
                                organizationManager,
                                alliance.secondOrganizationId()
                        );
                    });
                }
            }

            case DashboardActionPayload.RENAME_ORGANIZATION,
                 DashboardActionPayload.DISBAND_ORGANIZATION -> {
                for (UUID relatedId : allianceManager.relatedOrganizationIds(organization.id())) {
                    addOrganizationMembersById(targets, organizationManager, relatedId);
                }
            }

            default -> {
            }
        }
    }

    private static void addOrganizationMembersById(
            Set<UUID> targets,
            OrganizationManager manager,
            UUID organizationId
    ) {
        manager.findOrganizationById(organizationId).ifPresent(organization ->
                OrganizationDashboardSync.addOrganizationMembers(targets, organization)
        );
    }

    private static void collectAffectedPlayers(
            Set<UUID> targets,
            ServerPlayer actor,
            OrganizationManager manager,
            DashboardActionPayload action
    ) {
        targets.add(actor.getUUID());

        manager.findOrganizationForPlayer(actor.getUUID())
                .ifPresent(organization ->
                        OrganizationDashboardSync.addOrganizationMembers(targets, organization)
                );

        UUID targetId = tryParseUuid(action.targetId());

        if (targetId == null) {
            return;
        }

        switch (action.action()) {
            case DashboardActionPayload.ACCEPT_INVITATION,
                 DashboardActionPayload.DECLINE_INVITATION,
                 DashboardActionPayload.JOIN_OPEN_ORGANIZATION ->
                    manager.findOrganizationById(targetId)
                            .ifPresent(organization ->
                                    OrganizationDashboardSync.addOrganizationMembers(
                                            targets,
                                            organization
                                    )
                            );

            case DashboardActionPayload.INVITE_PLAYER,
                 DashboardActionPayload.CANCEL_INVITATION,
                 DashboardActionPayload.KICK_MEMBER,
                 DashboardActionPayload.SET_MEMBER_ROLE ->
                    targets.add(targetId);

            default -> {
            }
        }
    }

    private static void acceptInvitation(
            ServerPlayer player,
            OrganizationManager manager,
            String organizationId
    ) {
        UUID id = parseUuid(player, organizationId);

        if (id == null) {
            return;
        }

        OrganizationManager.AcceptStatus status =
                manager.acceptInvitation(
                        player.getUUID(),
                        player.getName().getString(),
                        id
                );

        switch (status) {
            case SUCCESS -> notice(player, "message.guildengine.invitation.accepted");
            case ORGANIZATION_NOT_FOUND -> notice(player, "message.guildengine.organization.not_found");
            case NOT_INVITED -> notice(player, "message.guildengine.invitation.unavailable");
            case ORGANIZATION_FULL -> notice(player, "message.guildengine.organization.target_full", singular());
            case ALREADY_IN_ORGANIZATION -> notice(player, "message.guildengine.organization.already_member", singular());
        }
    }

    private static void declineInvitation(
            ServerPlayer player,
            OrganizationManager manager,
            String organizationId
    ) {
        UUID id = parseUuid(player, organizationId);

        if (id == null) {
            return;
        }

        OrganizationManager.DeclineStatus status =
                manager.declineInvitation(player.getUUID(), id);

        switch (status) {
            case SUCCESS -> notice(player, "message.guildengine.invitation.declined");
            case ORGANIZATION_NOT_FOUND -> notice(player, "message.guildengine.organization.not_found");
            case NOT_INVITED -> notice(player, "message.guildengine.invitation.unavailable");
        }
    }

    private static void joinOpenOrganization(
            ServerPlayer player,
            OrganizationManager manager,
            String organizationId
    ) {
        UUID id = parseUuid(player, organizationId);

        if (id == null) {
            return;
        }

        OrganizationManager.JoinStatus status =
                manager.joinOpenOrganization(
                        player.getUUID(),
                        player.getName().getString(),
                        id
                );

        switch (status) {
            case SUCCESS -> notice(player, "message.guildengine.organization.joined", singular());
            case ORGANIZATION_NOT_FOUND -> notice(player, "message.guildengine.organization.not_found");
            case NOT_OPEN -> notice(player, "message.guildengine.organization.not_open", singular());
            case ORGANIZATION_FULL -> notice(player, "message.guildengine.organization.target_full", singular());
            case ALREADY_IN_ORGANIZATION -> notice(player, "message.guildengine.organization.already_member", singular());
        }
    }

    private static void invitePlayer(
            ServerPlayer sender,
            OrganizationManager manager,
            String playerId
    ) {
        UUID id = parseUuid(sender, playerId);

        if (id == null) {
            return;
        }

        ServerPlayer target =
                sender.level().getServer().getPlayerList().getPlayer(id);

        if (target == null) {
            notice(sender, "message.guildengine.player.not_online");
            return;
        }

        OrganizationManager.InviteStatus status =
                manager.inviteMember(
                        sender.getUUID(),
                        target.getUUID(),
                        target.getName().getString()
                );

        switch (status) {
            case SUCCESS -> {
                notice(sender, "message.guildengine.invitation.sent", target.getName().getString());
                notice(target, "message.guildengine.invitation.received", singular());
            }
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.invitation.no_invite_permission");
            case TARGET_ALREADY_IN_ORGANIZATION -> notice(sender, "message.guildengine.member.already_in_organization", singular());
            case ORGANIZATION_FULL -> notice(sender, "message.guildengine.organization.own_full", singular());
            case ALREADY_INVITED -> notice(sender, "message.guildengine.invitation.already_pending");
            case RECRUITMENT_CLOSED -> notice(sender, "message.guildengine.organization.recruitment_closed", singular());
        }
    }

    private static void cancelInvitation(
            ServerPlayer sender,
            OrganizationManager manager,
            String playerId
    ) {
        UUID id = parseUuid(sender, playerId);

        if (id == null) {
            return;
        }

        OrganizationManager.CancelInviteStatus status =
                manager.cancelInvitation(sender.getUUID(), id);

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.invitation.cancelled");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.invitation.no_manage_permission");
            case INVITATION_NOT_FOUND -> notice(sender, "message.guildengine.invitation.not_found");
        }
    }

    private static void kickMember(
            ServerPlayer sender,
            OrganizationManager manager,
            String playerId
    ) {
        UUID id = parseUuid(sender, playerId);

        if (id == null) {
            return;
        }

        OrganizationManager.KickStatus status =
                manager.kickMember(sender.getUUID(), id);

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.member.removed");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.member.no_remove_permission");
            case CANNOT_KICK_OWNER -> notice(sender, "message.guildengine.member.cannot_remove_owner");
            case TARGET_NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.member.not_a_member");
        }
    }

    private static void setMemberRole(
            ServerPlayer sender,
            OrganizationManager manager,
            String playerId,
            String roleId
    ) {
        UUID id = parseUuid(sender, playerId);

        if (id == null) {
            return;
        }

        OrganizationManager.RoleChangeStatus status =
                manager.changeMemberRole(sender.getUUID(), id, roleId);

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.member.role_updated");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.role.no_manage_permission");
            case CANNOT_CHANGE_OWNER -> notice(sender, "message.guildengine.role.cannot_change_owner");
            case TARGET_NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.member.not_a_member");
            case INVALID_ROLE -> notice(sender, "message.guildengine.role.invalid");
            case NO_CHANGE -> notice(sender, "message.guildengine.role.member_no_change");
        }
    }

    private static void setRolePermission(
            ServerPlayer sender,
            OrganizationManager manager,
            String roleId,
            String permissionId,
            boolean enabled
    ) {
        OrganizationPermission permission;

        try {
            permission = OrganizationPermission.fromId(permissionId);
        } catch (IllegalArgumentException exception) {
            notice(sender, "message.guildengine.role.permission_invalid");
            return;
        }

        OrganizationManager.PermissionChangeStatus status =
                manager.setRolePermission(
                        sender.getUUID(),
                        roleId,
                        permission,
                        enabled
                );

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.role.permission_updated");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.role.permission_owner_only");
            case CANNOT_EDIT_OWNER -> notice(sender, "message.guildengine.role.owner_permissions_fixed");
            case INVALID_ROLE -> notice(sender, "message.guildengine.role.invalid");
            case NO_CHANGE -> notice(sender, "message.guildengine.role.permission_no_change");
        }
    }

    private static void createRole(
            ServerPlayer sender,
            OrganizationManager manager,
            String requestedName
    ) {
        OrganizationManager.CustomRoleStatus status =
                manager.createCustomRole(sender.getUUID(), requestedName);

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.role.created", requestedName.strip());
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.role.create_owner_only");
            case INVALID_NAME -> notice(sender, "message.guildengine.role.invalid_name");
            case NAME_TAKEN -> notice(sender, "message.guildengine.role.name_taken");
            case ROLE_LIMIT_REACHED -> notice(sender, "message.guildengine.role.limit_reached", singular());
            case INVALID_ROLE, NO_CHANGE -> notice(sender, "message.guildengine.role.create_failed");
        }
    }

    private static void renameRole(
            ServerPlayer sender,
            OrganizationManager manager,
            String roleId,
            String requestedName
    ) {
        OrganizationManager.CustomRoleStatus status =
                manager.renameCustomRole(sender.getUUID(), roleId, requestedName);

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.role.renamed", requestedName.strip());
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.role.rename_owner_only");
            case INVALID_NAME -> notice(sender, "message.guildengine.role.invalid_name");
            case NAME_TAKEN -> notice(sender, "message.guildengine.role.name_taken");
            case INVALID_ROLE -> notice(sender, "message.guildengine.role.rename_custom_only");
            case ROLE_LIMIT_REACHED -> notice(sender, "message.guildengine.role.operation_unavailable");
            case NO_CHANGE -> notice(sender, "message.guildengine.role.no_change");
        }
    }

    private static void deleteRole(
            ServerPlayer sender,
            OrganizationManager manager,
            String roleId
    ) {
        OrganizationManager.CustomRoleStatus status =
                manager.deleteCustomRole(sender.getUUID(), roleId);

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.role.deleted");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.role.delete_owner_only");
            case INVALID_ROLE -> notice(sender, "message.guildengine.role.delete_custom_only");
            case INVALID_NAME, NAME_TAKEN, ROLE_LIMIT_REACHED, NO_CHANGE -> notice(sender, "message.guildengine.role.delete_failed");
        }
    }

    private static void setFriendlyFire(
            ServerPlayer sender,
            OrganizationManager manager,
            boolean enabled
    ) {
        OrganizationManager.SettingsChangeStatus status =
                manager.setFriendlyFire(sender.getUUID(), enabled);

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.settings.friendly_fire_updated");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.settings.no_permission");
            case INVALID_VALUE -> notice(sender, "message.guildengine.settings.invalid_value");
            case NO_CHANGE -> notice(sender, "message.guildengine.settings.friendly_fire_no_change");
        }
    }

    private static void setRecruitmentMode(
            ServerPlayer sender,
            OrganizationManager manager,
            String modeId
    ) {
        RecruitmentMode mode;

        try {
            mode = RecruitmentMode.fromId(modeId);
        } catch (IllegalArgumentException exception) {
            notice(sender, "message.guildengine.settings.recruitment_invalid");
            return;
        }

        OrganizationManager.SettingsChangeStatus status =
                manager.setRecruitmentMode(sender.getUUID(), mode);

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.settings.recruitment_updated", Component.translatable(mode.translationKey()));
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.settings.no_permission");
            case INVALID_VALUE -> notice(sender, "message.guildengine.settings.recruitment_invalid");
            case NO_CHANGE -> notice(sender, "message.guildengine.settings.recruitment_no_change");
        }
    }

    private static void setMemberLimit(
            ServerPlayer sender,
            OrganizationManager manager,
            String requestedLimit
    ) {
        final int limit;

        try {
            limit = Integer.parseInt(requestedLimit);
        } catch (NumberFormatException exception) {
            notice(sender, "message.guildengine.settings.member_limit_invalid");
            return;
        }

        OrganizationManager.SettingsChangeStatus status =
                manager.setMemberLimit(sender.getUUID(), limit);

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.settings.member_limit_updated", limit);
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.settings.no_permission");
            case INVALID_VALUE -> notice(sender, "message.guildengine.settings.member_limit_out_of_range");
            case NO_CHANGE -> notice(sender, "message.guildengine.settings.member_limit_no_change", limit);
        }
    }

    private static void leaveOrganization(
            ServerPlayer sender,
            OrganizationManager manager
    ) {
        OrganizationManager.LeaveStatus status =
                manager.leaveOrganization(sender.getUUID());

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.organization.left", singular());
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case OWNER_MUST_DISBAND -> notice(sender, "message.guildengine.organization.owner_must_disband", singular());
        }
    }

    private static void disbandOrganization(
            ServerPlayer sender,
            OrganizationManager manager
    ) {
        Optional<Organization> existingOrganization =
                manager.findOrganizationForPlayer(sender.getUUID());

        OrganizationManager.DisbandStatus status =
                manager.disbandOrganization(sender.getUUID());

        switch (status) {
            case SUCCESS -> {
                existingOrganization.ifPresent(organization ->
                        OrganizationChatService.get(sender.level().getServer())
                                .removeHistory(organization.id())
                );
                notice(sender, "message.guildengine.organization.disbanded", singular());
            }
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.organization.disband_owner_only", singular());
        }
    }


    private static void createOrganization(
            ServerPlayer sender,
            OrganizationManager manager,
            String requestedName,
            String requestedMotto
    ) {
        OrganizationManager.CreationStatus status = manager.createOrganization(
                sender.getUUID(),
                sender.getName().getString(),
                requestedName,
                requestedMotto
        );

        switch (status) {
            case SUCCESS -> notice(sender, Component.translatable(
                    "message.guildengine.organization.created", singular(), requestedName.strip()
            ));
            case INVALID_NAME -> notice(sender, Component.translatable(
                    "message.guildengine.organization.invalid_name", singular()
            ));
            case INVALID_MOTTO -> notice(sender, Component.translatable(
                    "message.guildengine.motto.invalid"
            ));
            case NAME_TAKEN -> notice(sender, Component.translatable(
                    "message.guildengine.organization.name_taken", singular()
            ));
            case ALREADY_IN_ORGANIZATION -> notice(sender, Component.translatable(
                    "message.guildengine.organization.already_member", singular()
            ));
        }
    }

    private static void renameOrganization(
            ServerPlayer sender,
            OrganizationManager manager,
            String requestedName
    ) {
        OrganizationManager.RenameStatus status = manager.renameOrganization(
                sender.getUUID(),
                requestedName
        );

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.organization.renamed", singular(), requestedName.strip());
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.organization.rename_no_permission", singular());
            case INVALID_NAME -> notice(sender, "message.guildengine.organization.invalid_name", singular());
            case NAME_TAKEN -> notice(sender, "message.guildengine.organization.name_taken", singular());
            case NO_CHANGE -> notice(sender, "message.guildengine.organization.rename_no_change", singular());
        }
    }

    private static void setLeaderTitle(
            ServerPlayer sender,
            OrganizationManager manager,
            String requestedTitle
    ) {
        OrganizationManager.LeaderTitleStatus status = manager.setLeaderTitle(
                sender.getUUID(),
                requestedTitle
        );

        switch (status) {
            case SUCCESS -> notice(sender, Component.translatable(
                    "message.guildengine.leader_title.updated",
                    requestedTitle.strip()
            ));
            case NOT_IN_ORGANIZATION -> notice(sender, Component.translatable(
                    "message.guildengine.not_in_organization",
                    singular()
            ));
            case NO_PERMISSION -> notice(sender, Component.translatable(
                    "message.guildengine.leader_title.owner_only"
            ));
            case INVALID_TITLE -> notice(sender, Component.translatable(
                    "message.guildengine.leader_title.invalid"
            ));
            case NO_CHANGE -> notice(sender, Component.translatable(
                    "message.guildengine.leader_title.no_change"
            ));
        }
    }

    private static void setMotto(
            ServerPlayer sender,
            OrganizationManager manager,
            String requestedMotto
    ) {
        OrganizationManager.MottoStatus status = manager.setMotto(
                sender.getUUID(),
                requestedMotto
        );

        switch (status) {
            case SUCCESS -> notice(sender, Component.translatable("message.guildengine.motto.updated"));
            case NOT_IN_ORGANIZATION -> notice(sender, Component.translatable(
                    "message.guildengine.not_in_organization", singular()
            ));
            case NO_PERMISSION -> notice(sender, Component.translatable("message.guildengine.motto.no_permission"));
            case INVALID_MOTTO -> notice(sender, Component.translatable("message.guildengine.motto.invalid"));
            case NO_CHANGE -> notice(sender, Component.translatable("message.guildengine.motto.no_change"));
        }
    }

    private static void sendChatMessage(
            ServerPlayer sender,
            OrganizationManager manager,
            String requestedMessage
    ) {
        if (!Config.ENABLE_CHAT.get()) {
            notice(sender, "message.guildengine.chat.disabled");
            return;
        }

        Optional<Organization> result =
                manager.findOrganizationForPlayer(sender.getUUID());

        if (result.isEmpty()) {
            notice(sender, "message.guildengine.chat.members_only", singular());
            return;
        }

        Organization organization = result.get();

        OrganizationChatService.SendStatus status =
                OrganizationChatService.get(sender.level().getServer()).sendMessage(
                        organization,
                        organization.getMember(sender.getUUID()),
                        sender.getName().getString(),
                        requestedMessage
                );

        switch (status) {
            case SUCCESS -> {
            }
            case NOT_A_MEMBER -> notice(sender, "message.guildengine.chat.not_member", singular());
            case EMPTY_MESSAGE -> notice(sender, "message.guildengine.chat.empty");
            case MESSAGE_TOO_LONG -> notice(sender, "message.guildengine.chat.too_long",
                    OrganizationChatService.MAX_MESSAGE_LENGTH);
            case INVALID_CHARACTERS -> notice(sender, "message.guildengine.chat.invalid_characters");
        }
    }

    private static Integer parseSlot(ServerPlayer player, String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            notice(player, Component.translatable("message.guildengine.treasury.invalid_slot"));
            return null;
        }
    }

    private static UUID parseUuid(ServerPlayer player, String value) {
        UUID id = tryParseUuid(value);

        if (id == null) {
            notice(player, "message.guildengine.dashboard.invalid_target");
        }

        return id;
    }

    private static UUID tryParseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static void notice(ServerPlayer player, String translationKey, Object... arguments) {
        player.sendSystemMessage(Component.translatable(translationKey, arguments));
    }

    private static void notice(ServerPlayer player, Component message) {
        player.sendSystemMessage(message);
    }

    private static String singular() {
        return Config.ORGANIZATION_SINGULAR.get();
    }
}
