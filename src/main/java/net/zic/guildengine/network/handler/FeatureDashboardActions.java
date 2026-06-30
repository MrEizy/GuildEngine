package net.zic.guildengine.network.handler;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.zic.guildengine.features.alliance.AllianceManager;
import net.zic.guildengine.features.territory.TerritoryManager;
import net.zic.guildengine.organization.tier.OrganizationTierManager;
import net.zic.guildengine.features.treasury.TreasuryManager;

import java.util.UUID;

import static net.zic.guildengine.network.handler.ServerPayloadSupport.notice;
import static net.zic.guildengine.network.handler.ServerPayloadSupport.parseAmount;
import static net.zic.guildengine.network.handler.ServerPayloadSupport.parseSlot;
import static net.zic.guildengine.network.handler.ServerPayloadSupport.parseUuid;
import static net.zic.guildengine.network.handler.ServerPayloadSupport.singular;

public final class FeatureDashboardActions {

    private FeatureDashboardActions() {
    }

    public static void proposeAlliance(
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

    public static void acceptAllianceRequest(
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

    public static void declineAllianceRequest(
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

    public static void cancelAllianceRequest(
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

    public static void endAlliance(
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

    public static void upgradeTerritoryAnchor(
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

    public static void upgradeOrganizationTier(
            ServerPlayer sender,
            OrganizationTierManager manager
    ) {
        switch (manager.upgrade(sender.getUUID())) {
            case SUCCESS -> notice(sender, "message.guildengine.tiers.upgraded");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.tiers.no_permission");
            case MAXIMUM_TIER -> notice(sender, "message.guildengine.tiers.maximum");
            case MEMBER_REQUIREMENT_NOT_MET -> notice(sender, "message.guildengine.tiers.members_required");
            case ITEM_COST_NOT_MET -> notice(sender, "message.guildengine.tiers.items_required");
            case TREASURY_DISABLED -> notice(sender, "message.guildengine.tiers.treasury_disabled");
            case INVALID_COST_CONFIGURATION -> notice(sender, "message.guildengine.tiers.invalid_cost_configuration");
        }
    }

    public static void renameTerritoryAnchor(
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

    public static void depositTreasuryStack(
            ServerPlayer sender,
            TreasuryManager manager,
            String slotValue,
            String amountValue
    ) {
        Integer slot = parseSlot(sender, slotValue);
        if (slot == null) {
            return;
        }

        Integer amount = parseAmount(sender, amountValue);
        if (amount == null) {
            return;
        }

        switch (manager.depositInventoryStack(sender, slot, amount)) {
            case SUCCESS -> notice(sender, Component.translatable("message.guildengine.treasury.deposited"));
            case FEATURE_DISABLED -> notice(sender, Component.translatable("message.guildengine.treasury.disabled"));
            case NOT_IN_ORGANIZATION -> notice(sender, Component.translatable(
                    "message.guildengine.not_in_organization",
                    singular()
            ));
            case NO_PERMISSION -> notice(sender, Component.translatable("message.guildengine.treasury.no_deposit_permission"));
            case INVALID_SLOT, INVALID_AMOUNT, EMPTY_STACK -> notice(sender, Component.translatable("message.guildengine.treasury.no_stack"));
            case TREASURY_FULL -> notice(sender, Component.translatable("message.guildengine.treasury.full"));
            case PLAYER_INVENTORY_FULL -> notice(sender, Component.translatable("message.guildengine.treasury.inventory_full"));
        }
    }

    public static void withdrawTreasuryStack(
            ServerPlayer sender,
            TreasuryManager manager,
            String slotValue,
            String amountValue
    ) {
        Integer slot = parseSlot(sender, slotValue);
        if (slot == null) {
            return;
        }

        Integer amount = parseAmount(sender, amountValue);
        if (amount == null) {
            return;
        }

        switch (manager.withdrawTreasuryStack(sender, slot, amount)) {
            case SUCCESS -> notice(sender, Component.translatable("message.guildengine.treasury.withdrawn"));
            case FEATURE_DISABLED -> notice(sender, Component.translatable("message.guildengine.treasury.disabled"));
            case NOT_IN_ORGANIZATION -> notice(sender, Component.translatable(
                    "message.guildengine.not_in_organization",
                    singular()
            ));
            case NO_PERMISSION -> notice(sender, Component.translatable("message.guildengine.treasury.no_withdraw_permission"));
            case INVALID_SLOT, INVALID_AMOUNT, EMPTY_STACK -> notice(sender, Component.translatable("message.guildengine.treasury.no_stack"));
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

}
