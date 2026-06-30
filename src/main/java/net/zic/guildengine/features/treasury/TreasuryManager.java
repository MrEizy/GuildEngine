package net.zic.guildengine.features.treasury;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.features.activity.OrganizationActivityCategory;
import net.zic.guildengine.features.activity.OrganizationActivityLogger;
import net.zic.guildengine.data.GuildEngineSavedData;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.tier.OrganizationTierCatalog;
import net.zic.guildengine.util.PlayerInventorySlots;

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
                OrganizationTierCatalog.current(organization).treasurySlots(),
                Config.TREASURY_MAX_SLOTS.get()
        );
    }

    public int stackLimitFor(Organization organization) {
        return Math.max(
                1,
                Math.min(
                        OrganizationTierCatalog.current(organization).treasuryStackLimit(),
                        Config.TREASURY_MAX_STACK_LIMIT.get()
                )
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
        return depositInventoryStack(player, inventorySlot, Integer.MAX_VALUE);
    }

    public ActionStatus depositInventoryStack(ServerPlayer player, int inventorySlot, int requestedAmount) {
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

        if (!PlayerInventorySlots.isMainInventorySlot(inventorySlot)) {
            return ActionStatus.INVALID_SLOT;
        }
        if (requestedAmount <= 0) {
            return ActionStatus.INVALID_AMOUNT;
        }

        ItemStack carried = player.getInventory().getItem(inventorySlot);
        if (carried.isEmpty()) {
            return ActionStatus.EMPTY_STACK;
        }

        ItemStack requested = carried.copyWithCount(Math.min(requestedAmount, carried.getCount()));
        ItemStack remainder = organization.treasury().insert(
                requested,
                capacityFor(organization),
                stackLimitFor(organization)
        );
        int moved = requested.getCount() - remainder.getCount();
        if (moved <= 0) {
            return ActionStatus.TREASURY_FULL;
        }

        carried.shrink(moved);
        if (carried.isEmpty()) {
            player.getInventory().setItem(inventorySlot, ItemStack.EMPTY);
        }
        player.inventoryMenu.broadcastChanges();
        OrganizationActivityLogger.record(
                organization,
                OrganizationActivityCategory.TREASURY,
                "treasury_deposited",
                player.getUUID(),
                player.getName().getString(),
                requested.getHoverName().getString(),
                Integer.toString(moved)
        );
        data.markChanged();
        return ActionStatus.SUCCESS;
    }

    public ActionStatus withdrawTreasuryStack(ServerPlayer player, int treasurySlot) {
        return withdrawTreasuryStack(player, treasurySlot, Integer.MAX_VALUE);
    }

    public ActionStatus withdrawTreasuryStack(ServerPlayer player, int treasurySlot, int requestedAmount) {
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
        if (requestedAmount <= 0) {
            return ActionStatus.INVALID_AMOUNT;
        }

        int capacity = capacityFor(organization);
        ItemStack extracted = organization.treasury().extractUpTo(treasurySlot, requestedAmount, capacity);
        if (extracted.isEmpty()) {
            return ActionStatus.EMPTY_STACK;
        }

        int originalCount = extracted.getCount();
        ItemStack remainder = extracted.copy();
        player.getInventory().add(remainder);
        int moved = originalCount - remainder.getCount();

        if (!remainder.isEmpty()) {
            organization.treasury().insert(remainder, capacity, stackLimitFor(organization));
        }
        if (moved <= 0) {
            return ActionStatus.PLAYER_INVENTORY_FULL;
        }

        player.inventoryMenu.broadcastChanges();
        OrganizationActivityLogger.record(
                organization,
                OrganizationActivityCategory.TREASURY,
                "treasury_withdrawn",
                player.getUUID(),
                player.getName().getString(),
                extracted.getHoverName().getString(),
                Integer.toString(moved)
        );
        data.markChanged();
        return ActionStatus.SUCCESS;
    }

    public enum ActionStatus {
        SUCCESS,
        FEATURE_DISABLED,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        INVALID_SLOT,
        INVALID_AMOUNT,
        EMPTY_STACK,
        TREASURY_FULL,
        PLAYER_INVENTORY_FULL
    }
}
