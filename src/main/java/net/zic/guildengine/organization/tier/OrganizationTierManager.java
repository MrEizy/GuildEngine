package net.zic.guildengine.organization.tier;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.features.activity.OrganizationActivityCategory;
import net.zic.guildengine.features.activity.OrganizationActivityLogger;
import net.zic.guildengine.data.GuildEngineSavedData;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.features.treasury.TreasuryManager;

import java.util.Optional;
import java.util.UUID;

public final class OrganizationTierManager {

    private final GuildEngineSavedData data;
    private final TreasuryManager treasuryManager;

    private OrganizationTierManager(MinecraftServer server) {
        this.data = GuildEngineSavedData.get(server);
        this.treasuryManager = TreasuryManager.get(server);
    }

    public static OrganizationTierManager get(MinecraftServer server) {
        return new OrganizationTierManager(server);
    }

    public UpgradeStatus upgrade(UUID senderId) {
        Optional<Organization> result = data.findByMember(senderId);
        if (result.isEmpty()) {
            return UpgradeStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();
        if (!organization.hasPermission(senderId, OrganizationPermission.UPGRADE_ORGANIZATION)) {
            return UpgradeStatus.NO_PERMISSION;
        }

        Optional<OrganizationTierDefinition> nextResult = OrganizationTierCatalog.next(organization);
        if (nextResult.isEmpty()) {
            return UpgradeStatus.MAXIMUM_TIER;
        }

        OrganizationTierDefinition currentTier = OrganizationTierCatalog.current(organization);
        OrganizationTierDefinition nextTier = nextResult.get();
        if (organization.memberCount() < nextTier.requiredMembers()) {
            return UpgradeStatus.MEMBER_REQUIREMENT_NOT_MET;
        }

        if (nextTier.hasUpgradeItemCost()) {
            if (!Config.ENABLE_TREASURY.get()) {
                return UpgradeStatus.TREASURY_DISABLED;
            }

            Identifier itemId = tryParseIdentifier(nextTier.upgradeItemId());
            if (itemId == null || !BuiltInRegistries.ITEM.containsKey(itemId)) {
                return UpgradeStatus.INVALID_COST_CONFIGURATION;
            }

            Item item = BuiltInRegistries.ITEM.getValue(itemId);
            int capacity = treasuryManager.capacityFor(organization);
            if (!organization.treasury().extractItem(item, nextTier.upgradeItemCount(), capacity)) {
                return UpgradeStatus.ITEM_COST_NOT_MET;
            }
        }

        organization.setTierId(nextTier.id());
        OrganizationActivityLogger.record(
                organization,
                OrganizationActivityCategory.SETTINGS,
                "tier_upgraded",
                senderId,
                "",
                nextTier.displayName(),
                currentTier.displayName()
        );
        data.markChanged();
        return UpgradeStatus.SUCCESS;
    }

    private static Identifier tryParseIdentifier(String value) {
        try {
            return Identifier.parse(value);
        } catch (RuntimeException exception) {
            return null;
        }
    }

    public enum UpgradeStatus {
        SUCCESS,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        MAXIMUM_TIER,
        MEMBER_REQUIREMENT_NOT_MET,
        ITEM_COST_NOT_MET,
        TREASURY_DISABLED,
        INVALID_COST_CONFIGURATION
    }
}
