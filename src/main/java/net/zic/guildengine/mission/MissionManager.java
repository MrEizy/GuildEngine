package net.zic.guildengine.mission;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.zic.guildengine.Config;
import net.zic.guildengine.data.GuildEngineSavedData;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.OrganizationRole;
import net.zic.guildengine.organization.OrganizationRoleHierarchy;
import net.zic.guildengine.organization.tier.OrganizationTierCatalog;
import net.zic.guildengine.territory.TerritoryManager;
import net.zic.guildengine.treasury.TreasuryManager;
import net.zic.guildengine.util.PlayerInventorySlots;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class MissionManager {

    public static final int MIN_TITLE_LENGTH = 3;
    public static final int MAX_TITLE_LENGTH = 48;
    public static final int MAX_DESCRIPTION_LENGTH = 160;
    public static final int MAX_REWARD_LENGTH = 64;
    public static final int MAX_OBJECTIVE_TARGET_LENGTH = 128;

    public static final String REWARD_SOURCE_NONE = "none";
    public static final String REWARD_SOURCE_TREASURY = "treasury";
    public static final String REWARD_SOURCE_INVENTORY = "inventory";

    private final MinecraftServer server;
    private final GuildEngineSavedData data;
    private final TreasuryManager treasuryManager;

    private MissionManager(MinecraftServer server) {
        this.server = server;
        this.data = GuildEngineSavedData.get(server);
        this.treasuryManager = TreasuryManager.get(server);
    }

    public static MissionManager get(MinecraftServer server) {
        return new MissionManager(server);
    }

    public CreateStatus createMission(
            UUID senderId,
            UUID assignedMemberId,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText
    ) {
        return createDirectMission(senderId, assignedMemberId, requestedTitle, requestedDescription, requestedRewardText);
    }

    public CreateStatus createDirectMission(
            UUID senderId,
            UUID assignedMemberId,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText
    ) {
        Optional<Organization> result = editableOrganization(senderId);
        if (result.isEmpty()) {
            return creationPrecheckStatus(senderId);
        }
        return createDirect(result.get(), null, senderId, assignedMemberId, requestedTitle, requestedDescription,
                requestedRewardText, MissionObjective.freeform(), 0L, false,
                REWARD_SOURCE_NONE, -1, 0);
    }

    public CreateStatus createDirectMission(
            ServerPlayer sender,
            UUID assignedMemberId,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText,
            String objectiveTypeId,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount
    ) {
        Optional<Organization> result = editableOrganization(sender.getUUID());
        if (result.isEmpty()) {
            return creationPrecheckStatus(sender.getUUID());
        }

        ObjectiveValidation objective = validatedObjective(
                sender, objectiveTypeId, objectiveTargetId, objectiveAmount, deadlineMinutes, automaticCompletion
        );
        if (objective.status() != CreateStatus.SUCCESS) {
            return objective.status();
        }

        return createDirect(result.get(), sender, sender.getUUID(), assignedMemberId, requestedTitle,
                requestedDescription, requestedRewardText, objective.objective(), objective.deadlineDurationMillis(),
                objective.automaticCompletion(), itemRewardSource, itemRewardSlot, itemRewardAmount);
    }

    public CreateStatus createDirectMission(
            ServerPlayer sender,
            UUID assignedMemberId,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText,
            String objectiveTypeId,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion
    ) {
        return createDirectMission(sender, assignedMemberId, requestedTitle, requestedDescription, requestedRewardText,
                objectiveTypeId, objectiveTargetId, objectiveAmount, deadlineMinutes, automaticCompletion,
                REWARD_SOURCE_NONE, -1, 0);
    }

    private CreateStatus createDirect(
            Organization organization,
            ServerPlayer rewardProvider,
            UUID senderId,
            UUID assignedMemberId,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText,
            MissionObjective objective,
            long deadlineDurationMillis,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount
    ) {
        if (!organization.containsMember(assignedMemberId)) {
            return CreateStatus.TARGET_NOT_IN_ORGANIZATION;
        }
        if (!canAssignTo(organization, senderId, assignedMemberId)) {
            return CreateStatus.CANNOT_ASSIGN_TO_TARGET;
        }

        CreateStatus limitStatus = missionCreationLimitStatus(organization, assignedMemberId);
        if (limitStatus != CreateStatus.SUCCESS) {
            return limitStatus;
        }

        MissionTextValidator.MissionText text = MissionTextValidator.validate(requestedTitle, requestedDescription, requestedRewardText);
        if (text.status() != CreateStatus.SUCCESS) {
            return text.status();
        }

        RewardReservation reservation = reserveItemReward(
                rewardProvider, organization, itemRewardSource, itemRewardSlot, itemRewardAmount
        );
        if (reservation.status() != CreateStatus.SUCCESS) {
            return reservation.status();
        }

        organization.addMission(OrganizationMission.createDirect(
                text.title(), text.description(), text.rewardText(), assignedMemberId, senderId, objective,
                deadlineDurationMillis, automaticCompletion, reservation.stack()
        ));
        data.markChanged();
        return CreateStatus.SUCCESS;
    }

    public CreateStatus createOpenMission(
            UUID senderId,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText
    ) {
        Optional<Organization> result = editableOrganization(senderId);
        if (result.isEmpty()) {
            return creationPrecheckStatus(senderId);
        }
        return createOpen(result.get(), null, senderId, requestedTitle, requestedDescription, requestedRewardText,
                MissionObjective.freeform(), 0L, false, REWARD_SOURCE_NONE, -1, 0);
    }

    public CreateStatus createOpenMission(
            ServerPlayer sender,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText,
            String objectiveTypeId,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount
    ) {
        Optional<Organization> result = editableOrganization(sender.getUUID());
        if (result.isEmpty()) {
            return creationPrecheckStatus(sender.getUUID());
        }

        ObjectiveValidation objective = validatedObjective(
                sender, objectiveTypeId, objectiveTargetId, objectiveAmount, deadlineMinutes, automaticCompletion
        );
        if (objective.status() != CreateStatus.SUCCESS) {
            return objective.status();
        }

        return createOpen(result.get(), sender, sender.getUUID(), requestedTitle, requestedDescription,
                requestedRewardText, objective.objective(), objective.deadlineDurationMillis(), objective.automaticCompletion(),
                itemRewardSource, itemRewardSlot, itemRewardAmount);
    }

    public CreateStatus createOpenMission(
            ServerPlayer sender,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText,
            String objectiveTypeId,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion
    ) {
        return createOpenMission(sender, requestedTitle, requestedDescription, requestedRewardText,
                objectiveTypeId, objectiveTargetId, objectiveAmount, deadlineMinutes, automaticCompletion,
                REWARD_SOURCE_NONE, -1, 0);
    }

    public CreateStatus createCompetitiveMission(
            ServerPlayer sender,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText,
            String objectiveTypeId,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount
    ) {
        Optional<Organization> result = editableOrganization(sender.getUUID());
        if (result.isEmpty()) {
            return creationPrecheckStatus(sender.getUUID());
        }

        ObjectiveValidation objective = validatedObjective(
                sender, objectiveTypeId, objectiveTargetId, objectiveAmount, deadlineMinutes, automaticCompletion
        );
        if (objective.status() != CreateStatus.SUCCESS) {
            return objective.status();
        }

        return createCompetitive(result.get(), sender, sender.getUUID(), requestedTitle, requestedDescription,
                requestedRewardText, objective.objective(), objective.deadlineDurationMillis(), objective.automaticCompletion(),
                itemRewardSource, itemRewardSlot, itemRewardAmount);
    }

    private CreateStatus createOpen(
            Organization organization,
            ServerPlayer rewardProvider,
            UUID senderId,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText,
            MissionObjective objective,
            long deadlineDurationMillis,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount
    ) {
        CreateStatus limitStatus = missionCreationLimitStatus(organization, null);
        if (limitStatus != CreateStatus.SUCCESS) {
            return limitStatus;
        }

        MissionTextValidator.MissionText text = MissionTextValidator.validate(requestedTitle, requestedDescription, requestedRewardText);
        if (text.status() != CreateStatus.SUCCESS) {
            return text.status();
        }

        RewardReservation reservation = reserveItemReward(
                rewardProvider, organization, itemRewardSource, itemRewardSlot, itemRewardAmount
        );
        if (reservation.status() != CreateStatus.SUCCESS) {
            return reservation.status();
        }

        organization.addMission(OrganizationMission.createOpen(
                text.title(), text.description(), text.rewardText(), senderId, objective, deadlineDurationMillis,
                automaticCompletion, reservation.stack()
        ));
        data.markChanged();
        return CreateStatus.SUCCESS;
    }

    private CreateStatus createCompetitive(
            Organization organization,
            ServerPlayer rewardProvider,
            UUID senderId,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText,
            MissionObjective objective,
            long deadlineDurationMillis,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount
    ) {
        CreateStatus limitStatus = missionCreationLimitStatus(organization, null);
        if (limitStatus != CreateStatus.SUCCESS) {
            return limitStatus;
        }

        MissionTextValidator.MissionText text = MissionTextValidator.validate(requestedTitle, requestedDescription, requestedRewardText);
        if (text.status() != CreateStatus.SUCCESS) {
            return text.status();
        }

        RewardReservation reservation = reserveItemReward(
                rewardProvider, organization, itemRewardSource, itemRewardSlot, itemRewardAmount
        );
        if (reservation.status() != CreateStatus.SUCCESS) {
            return reservation.status();
        }

        organization.addMission(OrganizationMission.createCompetitive(
                text.title(), text.description(), text.rewardText(), senderId, objective, deadlineDurationMillis,
                automaticCompletion, reservation.stack()
        ));
        data.markChanged();
        return CreateStatus.SUCCESS;
    }

    public TransitionStatus acceptAssignedMission(UUID senderId, UUID missionId) {
        Optional<MissionContext> context = findMissionForMember(senderId, missionId);
        if (context.isEmpty()) {
            return TransitionStatus.MISSION_NOT_FOUND;
        }
        OrganizationMission mission = context.get().mission();
        if (!mission.isAssignedTo(senderId)) {
            return TransitionStatus.NO_PERMISSION;
        }
        if (!mission.acceptDirect(senderId, System.currentTimeMillis())) {
            return TransitionStatus.INVALID_STATE;
        }
        data.markChanged();
        return TransitionStatus.SUCCESS;
    }

    public TransitionStatus claimOpenMission(UUID senderId, UUID missionId) {
        Optional<MissionContext> context = findMissionForMember(senderId, missionId);
        if (context.isEmpty()) {
            return TransitionStatus.MISSION_NOT_FOUND;
        }
        MissionContext value = context.get();
        if (value.mission().expireIfNeeded(System.currentTimeMillis())) {
            refundExpiredRewardIfPossible(value.organization(), value.mission());
            data.markChanged();
            return TransitionStatus.INVALID_STATE;
        }
        if (!canClaimOpenMission(value.organization(), senderId, value.mission())) {
            return value.mission().isOpenForClaim() || value.mission().canJoinCompetition(senderId)
                    ? TransitionStatus.NO_PERMISSION
                    : TransitionStatus.INVALID_STATE;
        }
        expireOrganizationMissions(value.organization());
        if (activeAssignedMissionsFor(value.organization(), senderId) >= Config.MAX_ACTIVE_MISSIONS_PER_MEMBER.get()) {
            return TransitionStatus.MEMBER_MISSION_LIMIT;
        }
        if (!value.mission().claim(senderId, System.currentTimeMillis())) {
            return TransitionStatus.INVALID_STATE;
        }
        data.markChanged();
        return TransitionStatus.SUCCESS;
    }

    public TransitionStatus abandonOpenMission(UUID senderId, UUID missionId) {
        Optional<MissionContext> context = findMissionForMember(senderId, missionId);
        if (context.isEmpty()) return TransitionStatus.MISSION_NOT_FOUND;
        OrganizationMission mission = context.get().mission();
        if (!mission.isAssignedTo(senderId)) return TransitionStatus.NO_PERMISSION;
        MissionObjective objective = mission.objectiveFor(senderId);
        if (objective.type() == MissionObjectiveType.DELIVER_ITEM && objective.progress() > 0) {
            return TransitionStatus.INVALID_STATE;
        }
        if (!mission.abandonClaim(senderId)) return TransitionStatus.INVALID_STATE;
        data.markChanged();
        return TransitionStatus.SUCCESS;
    }

    public TransitionStatus markReadyForReview(UUID senderId, UUID missionId) {
        Optional<MissionContext> context = findMissionForMember(senderId, missionId);
        if (context.isEmpty()) return TransitionStatus.MISSION_NOT_FOUND;
        OrganizationMission mission = context.get().mission();
        if (!mission.isAssignedTo(senderId)) return TransitionStatus.NO_PERMISSION;
        if (mission.expireIfNeeded(System.currentTimeMillis())) {
            refundExpiredRewardIfPossible(context.get().organization(), mission);
            data.markChanged();
            return TransitionStatus.INVALID_STATE;
        }
        if (mission.status() == MissionStatus.ASSIGNED && !mission.objectiveComplete(senderId)) {
            return TransitionStatus.OBJECTIVE_INCOMPLETE;
        }
        if (!mission.markReadyForReview(senderId)) return TransitionStatus.INVALID_STATE;
        data.markChanged();
        return TransitionStatus.SUCCESS;
    }

    public TransitionStatus approveCompletion(UUID senderId, UUID missionId) {
        return reviewMission(senderId, missionId, ReviewAction.APPROVE, null);
    }

    public TransitionStatus approveCompletion(ServerPlayer reviewer, UUID missionId) {
        return reviewMission(reviewer.getUUID(), missionId, ReviewAction.APPROVE, reviewer);
    }

    public TransitionStatus returnToMember(UUID senderId, UUID missionId) {
        return reviewMission(senderId, missionId, ReviewAction.RETURN, null);
    }

    public CancellationResult cancelMission(UUID senderId, UUID missionId) {
        Optional<MissionContext> context = findMissionForMember(senderId, missionId);
        if (context.isEmpty()) return CancellationResult.withStatus(TransitionStatus.MISSION_NOT_FOUND);
        MissionContext value = context.get();
        if (!canCancel(value.organization(), senderId, value.mission())) {
            return CancellationResult.withStatus(TransitionStatus.NO_PERMISSION);
        }
        if (value.mission().status().isTerminal()) {
            return CancellationResult.withStatus(TransitionStatus.INVALID_STATE);
        }
        if (!returnPendingRewardToTreasury(value.organization(), value.mission())) {
            return CancellationResult.withStatus(TransitionStatus.REWARD_REFUND_NO_SPACE);
        }
        UUID assigneeId = value.mission().assignedMemberId();
        String missionTitle = value.mission().title();
        if (!value.organization().removeMission(missionId)) {
            return CancellationResult.withStatus(TransitionStatus.MISSION_NOT_FOUND);
        }
        data.markChanged();
        return new CancellationResult(TransitionStatus.SUCCESS, assigneeId, missionTitle);
    }

    public TransitionStatus reclaimExpiredReward(UUID senderId, UUID missionId) {
        Optional<MissionContext> context = findMissionForMember(senderId, missionId);
        if (context.isEmpty()) return TransitionStatus.MISSION_NOT_FOUND;
        Organization organization = context.get().organization();
        OrganizationMission mission = context.get().mission();
        if (!organization.hasPermission(senderId, OrganizationPermission.ASSIGN_MISSIONS)) {
            return TransitionStatus.NO_PERMISSION;
        }
        if (mission.status() != MissionStatus.EXPIRED || !mission.hasUnclaimedItemReward()) {
            return TransitionStatus.REWARD_NOT_AVAILABLE;
        }
        if (!returnPendingRewardToTreasury(organization, mission)) {
            return TransitionStatus.REWARD_REFUND_NO_SPACE;
        }
        organization.removeMission(mission.id());
        data.markChanged();
        return TransitionStatus.SUCCESS;
    }

    public RewardClaimStatus claimItemReward(ServerPlayer player, UUID missionId) {
        Optional<MissionContext> context = findMissionForMember(player.getUUID(), missionId);
        if (context.isEmpty()) return RewardClaimStatus.MISSION_NOT_FOUND;
        OrganizationMission mission = context.get().mission();
        if (!mission.isAssignedTo(player.getUUID())) return RewardClaimStatus.NO_PERMISSION;
        if (mission.status() != MissionStatus.COMPLETED || !mission.hasUnclaimedItemReward()) {
            return RewardClaimStatus.INVALID_STATE;
        }
        RewardDelivery delivery = deliverPendingReward(player, mission);
        if (delivery.moved() <= 0) {
            return RewardClaimStatus.INVENTORY_FULL;
        }
        data.markChanged();
        return delivery.remaining() > 0 ? RewardClaimStatus.PARTIAL_SUCCESS : RewardClaimStatus.SUCCESS;
    }

    private TransitionStatus reviewMission(UUID senderId, UUID missionId, ReviewAction action, ServerPlayer reviewer) {
        Optional<MissionContext> context = findMissionForMember(senderId, missionId);
        if (context.isEmpty()) return TransitionStatus.MISSION_NOT_FOUND;
        MissionContext value = context.get();
        if (!canReview(value.organization(), senderId, value.mission())) return TransitionStatus.NO_PERMISSION;
        boolean changed = switch (action) {
            case APPROVE -> value.mission().complete();
            case RETURN -> value.mission().returnToAssigned();
        };
        if (!changed) return TransitionStatus.INVALID_STATE;

        if (action == ReviewAction.APPROVE && value.mission().hasUnclaimedItemReward()) {
            ServerPlayer assignee = server.getPlayerList().getPlayer(value.mission().assignedMemberId());
            if (assignee != null) {
                notifyRewardDelivery(assignee, deliverPendingReward(assignee, value.mission()));
            }
        }
        data.markChanged();
        return TransitionStatus.SUCCESS;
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

    private boolean expireOrganizationMissions(Organization organization, long now) {
        boolean changed = false;
        List<UUID> removableExpiredMissions = new ArrayList<>();
        for (OrganizationMission mission : organization.missions()) {
            if (mission.expireIfNeeded(now)) {
                changed = true;
            }
            if (mission.status() != MissionStatus.EXPIRED) {
                continue;
            }
            changed |= refundExpiredRewardIfPossible(organization, mission);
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

    public boolean recordEntityKill(ServerPlayer player, EntityType<?> entityType) {
        Optional<Organization> result = data.findByMember(player.getUUID());
        if (result.isEmpty() || !Config.ENABLE_MISSIONS.get()) return false;

        String entityId = BuiltInRegistries.ENTITY_TYPE.getKey(entityType).toString();
        boolean changed = expireOrganizationMissions(result.get());
        for (OrganizationMission mission : result.get().missions()) {
            MissionObjective objective = mission.objectiveFor(player.getUUID());
            if (mission.status() == MissionStatus.ASSIGNED
                    && mission.isAssignedTo(player.getUUID())
                    && objective.type() == MissionObjectiveType.KILL_ENTITY
                    && objective.targetId().equals(entityId)) {
                boolean progressed = objective.addProgress(1);
                changed |= progressed;
                if (progressed) {
                    changed |= completeIfAutomatic(player, mission);
                }
            }
        }
        if (changed) data.markChanged();
        return changed;
    }

    public boolean updateTrackedObjectives(ServerPlayer player) {
        Optional<Organization> result = data.findByMember(player.getUUID());
        if (result.isEmpty() || !Config.ENABLE_MISSIONS.get()) return false;
        Organization organization = result.get();
        boolean changed = expireOrganizationMissionsOncePerSweep(organization);

        for (OrganizationMission mission : organization.missions()) {
            if (mission.status() != MissionStatus.ASSIGNED || !mission.isAssignedTo(player.getUUID())) {
                continue;
            }
            MissionObjective objective = mission.objectiveFor(player.getUUID());
            boolean progressed = false;
            if (objective.type() == MissionObjectiveType.GATHER_ITEM) {
                progressed = updateGatherProgress(player, objective);
            } else if (objective.type() == MissionObjectiveType.VISIT_LOCATION) {
                progressed = updateLocationProgress(player, objective);
            }
            changed |= progressed;
            if (progressed) {
                changed |= completeIfAutomatic(player, mission);
            }
        }
        if (changed) data.markChanged();
        return changed;
    }

    public DeliveryStatus deliverItems(ServerPlayer player, UUID missionId) {
        Optional<MissionContext> context = findMissionForMember(player.getUUID(), missionId);
        if (context.isEmpty()) return DeliveryStatus.MISSION_NOT_FOUND;
        OrganizationMission mission = context.get().mission();
        if (!mission.isAssignedTo(player.getUUID())) return DeliveryStatus.NO_PERMISSION;
        if (mission.expireIfNeeded(System.currentTimeMillis())) {
            refundExpiredRewardIfPossible(context.get().organization(), mission);
            data.markChanged();
            return DeliveryStatus.INVALID_STATE;
        }
        MissionObjective objective = mission.objectiveFor(player.getUUID());
        if (mission.status() != MissionStatus.ASSIGNED
                || objective.type() != MissionObjectiveType.DELIVER_ITEM
                || mission.objectiveComplete(player.getUUID())) {
            return DeliveryStatus.INVALID_STATE;
        }

        Identifier itemId = tryParseIdentifier(objective.targetId());
        if (itemId == null || !BuiltInRegistries.ITEM.containsKey(itemId)) {
            return DeliveryStatus.INVALID_STATE;
        }
        Item item = BuiltInRegistries.ITEM.getValue(itemId);
        int remaining = objective.requiredAmount() - objective.progress();
        if (countInventoryItems(player, item) < remaining) {
            return DeliveryStatus.INSUFFICIENT_ITEMS;
        }

        removeInventoryItems(player, item, remaining);
        objective.addProgress(remaining);
        completeIfAutomatic(player, mission);
        data.markChanged();
        return DeliveryStatus.SUCCESS;
    }

    private RewardReservation reserveItemReward(
            ServerPlayer provider,
            Organization organization,
            String requestedSource,
            int sourceSlot,
            int requestedAmount
    ) {
        String source = requestedSource == null || requestedSource.isBlank()
                ? REWARD_SOURCE_NONE
                : requestedSource;
        if (REWARD_SOURCE_NONE.equals(source)) {
            return RewardReservation.success(ItemStack.EMPTY);
        }
        if (!Config.ENABLE_TREASURY.get() || !Config.ALLOW_ITEM_MISSION_REWARDS.get()) {
            return RewardReservation.invalid(CreateStatus.ITEM_REWARDS_DISABLED);
        }
        if (provider == null) {
            return RewardReservation.invalid(CreateStatus.INVALID_REWARD_SOURCE);
        }
        if (requestedAmount <= 0) {
            return RewardReservation.invalid(CreateStatus.INVALID_ITEM_REWARD_AMOUNT);
        }

        if (REWARD_SOURCE_TREASURY.equals(source)) {
            if (!treasuryManager.canWithdraw(organization, provider.getUUID())) {
                return RewardReservation.invalid(CreateStatus.NO_REWARD_PERMISSION);
            }
            ItemStack extracted = organization.treasury().extractAmount(
                    sourceSlot, requestedAmount, treasuryManager.capacityFor(organization)
            );
            return extracted.isEmpty()
                    ? RewardReservation.invalid(CreateStatus.REWARD_STACK_UNAVAILABLE)
                    : RewardReservation.success(extracted);
        }

        if (REWARD_SOURCE_INVENTORY.equals(source)) {
            if (!PlayerInventorySlots.isMainInventorySlot(sourceSlot)) {
                return RewardReservation.invalid(CreateStatus.REWARD_STACK_UNAVAILABLE);
            }
            ItemStack carried = provider.getInventory().getItem(sourceSlot);
            if (carried.isEmpty() || requestedAmount > carried.getCount()) {
                return RewardReservation.invalid(CreateStatus.REWARD_STACK_UNAVAILABLE);
            }
            ItemStack reserved = carried.copy();
            reserved.setCount(requestedAmount);
            carried.shrink(requestedAmount);
            provider.getInventory().setChanged();
            provider.inventoryMenu.broadcastChanges();
            return RewardReservation.success(reserved);
        }

        return RewardReservation.invalid(CreateStatus.INVALID_REWARD_SOURCE);
    }

    private boolean refundExpiredRewardIfPossible(Organization organization, OrganizationMission mission) {
        if (mission.status() != MissionStatus.EXPIRED || !mission.hasUnclaimedItemReward()) {
            return false;
        }
        return returnPendingRewardToTreasury(organization, mission);
    }

    private boolean returnPendingRewardToTreasury(Organization organization, OrganizationMission mission) {
        ItemStack reward = mission.unclaimedItemReward();
        if (reward.isEmpty()) {
            return true;
        }
        int capacity = treasuryManager.capacityFor(organization);
        int stackLimit = treasuryManager.stackLimitFor(organization);
        if (!organization.treasury().canInsertFully(reward, capacity, stackLimit)) {
            return false;
        }
        organization.treasury().insert(reward, capacity, stackLimit);
        return mission.clearUnclaimedItemReward();
    }

    private RewardDelivery deliverPendingReward(ServerPlayer player, OrganizationMission mission) {
        ItemStack pending = mission.unclaimedItemReward();
        if (pending.isEmpty()) {
            return new RewardDelivery(0, 0);
        }
        int originalCount = pending.getCount();
        player.getInventory().add(pending);
        int moved = originalCount - pending.getCount();
        if (moved > 0) {
            mission.reduceUnclaimedItemReward(moved);
            player.inventoryMenu.broadcastChanges();
        }
        return new RewardDelivery(moved, mission.unclaimedItemRewardCount());
    }

    private void notifyRewardDelivery(ServerPlayer player, RewardDelivery delivery) {
        if (delivery.moved() <= 0) {
            player.sendSystemMessage(Component.translatable("message.guildengine.mission.item_reward_pending"));
        } else if (delivery.remaining() > 0) {
            player.sendSystemMessage(Component.translatable("message.guildengine.mission.item_reward_partial"));
        } else {
            player.sendSystemMessage(Component.translatable("message.guildengine.mission.item_reward_granted"));
        }
    }

    private boolean updateGatherProgress(ServerPlayer player, MissionObjective objective) {
        Identifier itemId = tryParseIdentifier(objective.targetId());
        if (itemId == null || !BuiltInRegistries.ITEM.containsKey(itemId)) return false;
        Item item = BuiltInRegistries.ITEM.getValue(itemId);
        return objective.setProgress(countInventoryItems(player, item));
    }

    private static int countInventoryItems(ServerPlayer player, Item item) {
        int count = 0;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    private static void removeInventoryItems(ServerPlayer player, Item item, int amount) {
        int remaining = amount;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (remaining <= 0) {
                break;
            }
            if (!stack.is(item)) {
                continue;
            }
            int removed = Math.min(remaining, stack.getCount());
            stack.shrink(removed);
            remaining -= removed;
        }
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
    }

    private boolean updateLocationProgress(ServerPlayer player, MissionObjective objective) {
        if (!TerritoryManager.dimensionId(player.level()).equals(objective.locationDimensionId())) {
            return false;
        }
        long dx = player.blockPosition().getX() - objective.locationX();
        long dy = player.blockPosition().getY() - objective.locationY();
        long dz = player.blockPosition().getZ() - objective.locationZ();
        long radius = objective.locationRadius();
        return dx * dx + dy * dy + dz * dz <= radius * radius && objective.setProgress(1);
    }

    private boolean completeIfAutomatic(ServerPlayer player, OrganizationMission mission) {
        if (!mission.completeAutomatically(player.getUUID())) {
            return false;
        }
        player.sendSystemMessage(Component.translatable(
                "message.guildengine.mission.automatically_completed", mission.title()
        ));
        if (mission.hasUnclaimedItemReward()) {
            notifyRewardDelivery(player, deliverPendingReward(player, mission));
        }
        return true;
    }

    private ObjectiveValidation validatedObjective(
            ServerPlayer sender,
            String objectiveTypeId,
            String objectiveTargetId,
            int requestedAmount,
            int deadlineMinutes,
            boolean automaticCompletion
    ) {
        MissionObjectiveType type;
        try {
            type = MissionObjectiveType.fromId(objectiveTypeId);
        } catch (IllegalArgumentException exception) {
            return ObjectiveValidation.invalid(CreateStatus.INVALID_OBJECTIVE);
        }

        if (automaticCompletion && !Config.ALLOW_AUTOMATIC_MISSION_COMPLETION.get()) {
            return ObjectiveValidation.invalid(CreateStatus.AUTOMATIC_COMPLETION_DISABLED);
        }
        if (automaticCompletion && !type.supportsAutomaticCompletion()) {
            return ObjectiveValidation.invalid(CreateStatus.INVALID_AUTOMATIC_COMPLETION);
        }

        if (deadlineMinutes < 0 || deadlineMinutes > Config.MAX_MISSION_DEADLINE_MINUTES.get()) {
            return ObjectiveValidation.invalid(CreateStatus.INVALID_DEADLINE);
        }
        long deadlineDurationMillis = deadlineMinutes == 0
                ? 0L
                : deadlineMinutes * 60_000L;

        if (type == MissionObjectiveType.FREEFORM) {
            return new ObjectiveValidation(CreateStatus.SUCCESS, MissionObjective.freeform(), deadlineDurationMillis, false);
        }
        if (type == MissionObjectiveType.VISIT_LOCATION) {
            return new ObjectiveValidation(
                    CreateStatus.SUCCESS,
                    MissionObjective.visitLocation(
                            TerritoryManager.dimensionId(sender.level()), sender.blockPosition(), Config.MISSION_VISIT_RADIUS.get()
                    ),
                    deadlineDurationMillis,
                    automaticCompletion
            );
        }
        if (requestedAmount < 1 || requestedAmount > Config.MAX_MISSION_OBJECTIVE_AMOUNT.get()) {
            return ObjectiveValidation.invalid(CreateStatus.INVALID_OBJECTIVE_AMOUNT);
        }

        String targetId = objectiveTargetId.strip();
        if (targetId.isEmpty() || targetId.length() > MAX_OBJECTIVE_TARGET_LENGTH) {
            return ObjectiveValidation.invalid(CreateStatus.INVALID_OBJECTIVE_TARGET);
        }
        Identifier id = tryParseIdentifier(targetId);
        if (id == null) return ObjectiveValidation.invalid(CreateStatus.INVALID_OBJECTIVE_TARGET);

        if (type == MissionObjectiveType.KILL_ENTITY) {
            if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
                return ObjectiveValidation.invalid(CreateStatus.INVALID_OBJECTIVE_TARGET);
            }
            return new ObjectiveValidation(
                    CreateStatus.SUCCESS, MissionObjective.killEntity(id.toString(), requestedAmount), deadlineDurationMillis,
                    automaticCompletion
            );
        }
        if (!BuiltInRegistries.ITEM.containsKey(id)) {
            return ObjectiveValidation.invalid(CreateStatus.INVALID_OBJECTIVE_TARGET);
        }
        MissionObjective objective = type == MissionObjectiveType.DELIVER_ITEM
                ? MissionObjective.deliverItem(id.toString(), requestedAmount)
                : MissionObjective.gatherItem(id.toString(), requestedAmount);
        return new ObjectiveValidation(CreateStatus.SUCCESS, objective, deadlineDurationMillis, automaticCompletion);
    }

    private CreateStatus missionCreationLimitStatus(Organization organization, UUID assignedMemberId) {
        expireOrganizationMissions(organization);
        if (activeMissionsFor(organization) >= Math.min(
                Config.MAX_ACTIVE_MISSIONS_PER_ORGANIZATION.get(),
                OrganizationTierCatalog.current(organization).maximumActiveMissions()
        )) {
            return CreateStatus.ORGANIZATION_MISSION_LIMIT;
        }
        if (assignedMemberId != null
                && activeAssignedMissionsFor(organization, assignedMemberId) >= Config.MAX_ACTIVE_MISSIONS_PER_MEMBER.get()) {
            return CreateStatus.MEMBER_MISSION_LIMIT;
        }
        return CreateStatus.SUCCESS;
    }

    private static long activeMissionsFor(Organization organization) {
        return organization.missions().stream()
                .filter(mission -> !mission.status().isTerminal())
                .count();
    }

    private static long activeAssignedMissionsFor(Organization organization, UUID memberId) {
        return organization.missions().stream()
                .filter(mission -> !mission.status().isTerminal() && mission.isAssignedTo(memberId))
                .count();
    }

    private static Identifier tryParseIdentifier(String value) {
        try {
            return Identifier.parse(value);
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private Optional<Organization> editableOrganization(UUID senderId) {
        if (!Config.ENABLE_MISSIONS.get()) return Optional.empty();
        return data.findByMember(senderId).filter(organization -> organization.hasPermission(senderId, OrganizationPermission.ASSIGN_MISSIONS));
    }

    private CreateStatus creationPrecheckStatus(UUID senderId) {
        if (!Config.ENABLE_MISSIONS.get()) return CreateStatus.FEATURE_DISABLED;
        Optional<Organization> organization = data.findByMember(senderId);
        if (organization.isEmpty()) return CreateStatus.NOT_IN_ORGANIZATION;
        return organization.get().hasPermission(senderId, OrganizationPermission.ASSIGN_MISSIONS)
                ? CreateStatus.SUCCESS : CreateStatus.NO_PERMISSION;
    }

    private Optional<MissionContext> findMissionForMember(UUID memberId, UUID missionId) {
        return data.findByMember(memberId).map(organization -> {
            OrganizationMission mission = organization.getMission(missionId);
            return mission == null ? null : new MissionContext(organization, mission);
        });
    }

    public static boolean canAssignTo(Organization organization, UUID senderId, UUID targetId) {
        if (targetId == null || senderId.equals(targetId) || organization.isOwner(targetId)) return false;
        if (organization.isOwner(senderId)) return organization.containsMember(targetId);
        OrganizationRole senderRole = organization.getMemberRole(senderId);
        OrganizationRole targetRole = organization.getMemberRole(targetId);
        return senderRole != null && targetRole != null && OrganizationRoleHierarchy.outranks(senderRole, targetRole);
    }

    public static boolean canClaimOpenMission(Organization organization, UUID viewerId, OrganizationMission mission) {
        return (mission.isOpenForClaim() || mission.canJoinCompetition(viewerId))
                && canAssignTo(organization, mission.assignedById(), viewerId);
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

    private enum ReviewAction { APPROVE, RETURN }
    private record MissionContext(Organization organization, OrganizationMission mission) { }
    private record RewardDelivery(int moved, int remaining) { }
    private record RewardReservation(CreateStatus status, ItemStack stack) {
        private static RewardReservation success(ItemStack stack) { return new RewardReservation(CreateStatus.SUCCESS, stack); }
        private static RewardReservation invalid(CreateStatus status) { return new RewardReservation(status, ItemStack.EMPTY); }
    }
    private record ObjectiveValidation(CreateStatus status, MissionObjective objective, long deadlineDurationMillis, boolean automaticCompletion) {
        private static ObjectiveValidation invalid(CreateStatus status) {
            return new ObjectiveValidation(status, MissionObjective.freeform(), 0L, false);
        }
    }

    public record CancellationResult(TransitionStatus status, UUID assignedMemberId, String missionTitle) {
        private static CancellationResult withStatus(TransitionStatus status) {
            return new CancellationResult(status, null, "");
        }
    }

    public enum CreateStatus {
        SUCCESS, FEATURE_DISABLED, NOT_IN_ORGANIZATION, NO_PERMISSION,
        TARGET_NOT_IN_ORGANIZATION, CANNOT_ASSIGN_TO_TARGET,
        INVALID_TITLE, INVALID_DESCRIPTION, INVALID_REWARD,
        INVALID_OBJECTIVE, INVALID_OBJECTIVE_TARGET, INVALID_OBJECTIVE_AMOUNT, INVALID_DEADLINE,
        AUTOMATIC_COMPLETION_DISABLED, INVALID_AUTOMATIC_COMPLETION,
        ITEM_REWARDS_DISABLED, INVALID_REWARD_SOURCE, INVALID_ITEM_REWARD_AMOUNT,
        REWARD_STACK_UNAVAILABLE, NO_REWARD_PERMISSION,
        ORGANIZATION_MISSION_LIMIT, MEMBER_MISSION_LIMIT
    }

    public enum TransitionStatus {
        SUCCESS, MISSION_NOT_FOUND, NO_PERMISSION, INVALID_STATE, OBJECTIVE_INCOMPLETE,
        MEMBER_MISSION_LIMIT, REWARD_NOT_AVAILABLE, REWARD_REFUND_NO_SPACE
    }

    public enum DeliveryStatus {
        SUCCESS, MISSION_NOT_FOUND, NO_PERMISSION, INVALID_STATE, INSUFFICIENT_ITEMS
    }

    public enum RewardClaimStatus {
        SUCCESS, PARTIAL_SUCCESS, MISSION_NOT_FOUND, NO_PERMISSION, INVALID_STATE, INVENTORY_FULL
    }
}
