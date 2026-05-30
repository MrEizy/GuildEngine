package net.zic.guildengine.organization.tier;

public record OrganizationTierDefinition(
        String id,
        String displayName,
        int maximumMembers,
        int treasurySlots,
        int treasuryStackLimit,
        int maximumActiveMissions,
        int maximumStandards,
        int maximumCustomRoles,
        int requiredMembers,
        String upgradeItemId,
        int upgradeItemCount
) {

    public boolean hasUpgradeItemCost() {
        return !upgradeItemId.isBlank() && upgradeItemCount > 0;
    }
}
