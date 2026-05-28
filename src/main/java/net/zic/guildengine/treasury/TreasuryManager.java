package net.zic.guildengine.treasury;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.zic.guildengine.Config;
import net.zic.guildengine.data.GuildEngineSavedData;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationPermission;

import java.util.Optional;
import java.util.UUID;


public final class TreasuryManager {

    private final GuildEngineSavedData data;

    private TreasuryManager(GuildEngineSavedData data) {
        this.data = data;
    }

    public static TreasuryManager get(MinecraftServer server) {
        return new TreasuryManager(GuildEngineSavedData.get(server));
    }

    public int capacityFor(Organization organization) {
        return Math.min(
                Config.TREASURY_BASE_SLOTS.get(),
                Config.TREASURY_MAX_SLOTS.get()
        );
    }

    public boolean canView(Organization organization, UUID playerId) {
        return Config.TREASURY_ALLOW_MEMBER_VIEWING.get()
                || organization.hasPermission(playerId, OrganizationPermission.VIEW_TREASURY)
                || organization.hasPermission(playerId, OrganizationPermission.MANAGE_TREASURY);
    }

    public boolean canDeposit(Organization organization, UUID playerId) {
        return Config.TREASURY_ALLOW_MEMBER_DEPOSITS.get()
                || organization.hasPermission(playerId, OrganizationPermission.DEPOSIT_TREASURY)
                || organization.hasPermission(playerId, OrganizationPermission.MANAGE_TREASURY);
    }

    public boolean canWithdraw(Organization organization, UUID playerId) {
        return organization.hasPermission(playerId, OrganizationPermission.WITHDRAW_TREASURY)
                || organization.hasPermission(playerId, OrganizationPermission.MANAGE_TREASURY);
    }

    public ActionStatus depositInventoryStack(ServerPlayer player, int inventorySlot) {
        if (!Config.ENABLE_TREASURY.get()) {
            return ActionStatus.FEATURE_DISABLED;
        }

        Optional<Organization> result = data.findByMember(player.getUUID());
        if (result.isEmpty()) {
            return ActionStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();
        if (!canDeposit(organization, player.getUUID())) {
            return ActionStatus.NO_PERMISSION;
        }

        if (inventorySlot < 0 || inventorySlot >= player.getInventory().getContainerSize()) {
            return ActionStatus.INVALID_SLOT;
        }

        ItemStack carried = player.getInventory().getItem(inventorySlot);
        if (carried.isEmpty()) {
            return ActionStatus.EMPTY_STACK;
        }

        ItemStack remainder = organization.treasury().insert(carried, capacityFor(organization));
        if (remainder.getCount() == carried.getCount()) {
            return ActionStatus.TREASURY_FULL;
        }

        player.getInventory().setItem(inventorySlot, remainder);
        player.inventoryMenu.broadcastChanges();
        data.markChanged();
        return ActionStatus.SUCCESS;
    }

    public ActionStatus withdrawTreasuryStack(ServerPlayer player, int treasurySlot) {
        if (!Config.ENABLE_TREASURY.get()) {
            return ActionStatus.FEATURE_DISABLED;
        }

        Optional<Organization> result = data.findByMember(player.getUUID());
        if (result.isEmpty()) {
            return ActionStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();
        if (!canWithdraw(organization, player.getUUID())) {
            return ActionStatus.NO_PERMISSION;
        }

        int capacity = capacityFor(organization);
        ItemStack extracted = organization.treasury().extract(treasurySlot, capacity);
        if (extracted.isEmpty()) {
            return ActionStatus.EMPTY_STACK;
        }

        int originalCount = extracted.getCount();
        ItemStack remainder = extracted.copy();
        player.getInventory().add(remainder);
        int moved = originalCount - remainder.getCount();

        if (!remainder.isEmpty()) {
            organization.treasury().insert(remainder, capacity);
        }
        if (moved <= 0) {
            return ActionStatus.PLAYER_INVENTORY_FULL;
        }

        player.inventoryMenu.broadcastChanges();
        data.markChanged();
        return ActionStatus.SUCCESS;
    }

    public enum ActionStatus {
        SUCCESS,
        FEATURE_DISABLED,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        INVALID_SLOT,
        EMPTY_STACK,
        TREASURY_FULL,
        PLAYER_INVENTORY_FULL
    }
}
