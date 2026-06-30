package net.zic.guildengine.features.mission;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.features.treasury.TreasuryManager;
import net.zic.guildengine.util.PlayerInventorySlots;

public final class MissionRewardService {

    private final TreasuryManager treasuryManager;

    public MissionRewardService(TreasuryManager treasuryManager) {
        this.treasuryManager = treasuryManager;
    }

    public RewardReservation reserveItemReward(
            ServerPlayer provider,
            Organization organization,
            String requestedSource,
            int sourceSlot,
            int requestedAmount
    ) {
        String source = requestedSource == null || requestedSource.isBlank()
                ? MissionManager.REWARD_SOURCE_NONE
                : requestedSource;
        if (MissionManager.REWARD_SOURCE_NONE.equals(source)) {
            return RewardReservation.success(ItemStack.EMPTY);
        }
        if (!Config.ENABLE_TREASURY.get() || !Config.ALLOW_ITEM_MISSION_REWARDS.get()) {
            return RewardReservation.invalid(MissionManager.CreateStatus.ITEM_REWARDS_DISABLED);
        }
        if (provider == null) {
            return RewardReservation.invalid(MissionManager.CreateStatus.INVALID_REWARD_SOURCE);
        }
        if (requestedAmount <= 0) {
            return RewardReservation.invalid(MissionManager.CreateStatus.INVALID_ITEM_REWARD_AMOUNT);
        }

        if (MissionManager.REWARD_SOURCE_TREASURY.equals(source)) {
            if (!treasuryManager.canWithdraw(organization, provider.getUUID())) {
                return RewardReservation.invalid(MissionManager.CreateStatus.NO_REWARD_PERMISSION);
            }
            ItemStack extracted = organization.treasury().extractAmount(
                    sourceSlot, requestedAmount, treasuryManager.capacityFor(organization)
            );
            return extracted.isEmpty()
                    ? RewardReservation.invalid(MissionManager.CreateStatus.REWARD_STACK_UNAVAILABLE)
                    : RewardReservation.success(extracted);
        }

        if (MissionManager.REWARD_SOURCE_INVENTORY.equals(source)) {
            if (!PlayerInventorySlots.isMainInventorySlot(sourceSlot)) {
                return RewardReservation.invalid(MissionManager.CreateStatus.REWARD_STACK_UNAVAILABLE);
            }
            ItemStack carried = provider.getInventory().getItem(sourceSlot);
            if (carried.isEmpty() || requestedAmount > carried.getCount()) {
                return RewardReservation.invalid(MissionManager.CreateStatus.REWARD_STACK_UNAVAILABLE);
            }
            ItemStack reserved = carried.copy();
            reserved.setCount(requestedAmount);
            carried.shrink(requestedAmount);
            provider.getInventory().setChanged();
            provider.inventoryMenu.broadcastChanges();
            return RewardReservation.success(reserved);
        }

        return RewardReservation.invalid(MissionManager.CreateStatus.INVALID_REWARD_SOURCE);
    }

    public boolean refundExpiredRewardIfPossible(Organization organization, OrganizationMission mission) {
        if (mission.status() != MissionStatus.EXPIRED || !mission.hasUnclaimedItemReward()) {
            return false;
        }
        return returnPendingRewardToTreasury(organization, mission);
    }

    public boolean returnPendingRewardToTreasury(Organization organization, OrganizationMission mission) {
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

    public RewardDelivery deliverPendingReward(ServerPlayer player, OrganizationMission mission) {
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

    public void notifyRewardDelivery(ServerPlayer player, RewardDelivery delivery) {
        if (delivery.moved() <= 0) {
            player.sendSystemMessage(Component.translatable("message.guildengine.mission.item_reward_pending"));
        } else if (delivery.remaining() > 0) {
            player.sendSystemMessage(Component.translatable("message.guildengine.mission.item_reward_partial"));
        } else {
            player.sendSystemMessage(Component.translatable("message.guildengine.mission.item_reward_granted"));
        }
    }

    public record RewardDelivery(int moved, int remaining) { }

    public record RewardReservation(MissionManager.CreateStatus status, ItemStack stack) {
        public static RewardReservation success(ItemStack stack) {
            return new RewardReservation(MissionManager.CreateStatus.SUCCESS, stack);
        }

        public static RewardReservation invalid(MissionManager.CreateStatus status) {
            return new RewardReservation(status, ItemStack.EMPTY);
        }
    }
}
