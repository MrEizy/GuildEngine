package net.zic.guildengine.organization.tier;

import net.zic.guildengine.config.Config;
import net.zic.guildengine.organization.Organization;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public final class OrganizationTierCatalog {

    private static TierConfigSnapshot cachedSnapshot = TierConfigSnapshot.empty();
    private static List<OrganizationTierDefinition> cachedDefinitions = List.of();

    private OrganizationTierCatalog() {
    }

    public static List<OrganizationTierDefinition> tiers() {
        TierConfigSnapshot snapshot = TierConfigSnapshot.create();

        synchronized (OrganizationTierCatalog.class) {
            if (!snapshot.equals(cachedSnapshot)) {
                cachedSnapshot = snapshot;
                cachedDefinitions = parseDefinitions(snapshot);
            }
            return cachedDefinitions;
        }
    }

    public static OrganizationTierDefinition current(Organization organization) {
        List<OrganizationTierDefinition> definitions = tiers();
        return definitions.stream()
                .filter(tier -> tier.id().equals(organization.tierId()))
                .findFirst()
                .orElse(definitions.getFirst());
    }

    public static Optional<OrganizationTierDefinition> next(Organization organization) {
        List<OrganizationTierDefinition> definitions = tiers();
        OrganizationTierDefinition current = current(organization);
        int index = definitions.indexOf(current);
        return index >= 0 && index + 1 < definitions.size()
                ? Optional.of(definitions.get(index + 1))
                : Optional.empty();
    }

    public static int levelOf(OrganizationTierDefinition definition) {
        int index = tiers().indexOf(definition);
        return index < 0 ? 1 : index + 1;
    }

    private static List<OrganizationTierDefinition> parseDefinitions(TierConfigSnapshot snapshot) {
        List<OrganizationTierDefinition> splitDefinitions = parseSplitDefinitions(snapshot);
        if (!splitDefinitions.isEmpty()) {
            return splitDefinitions;
        }

        List<OrganizationTierDefinition> legacyDefinitions = parseLegacyDefinitions(snapshot.legacyDefinitions());
        if (!legacyDefinitions.isEmpty()) {
            return legacyDefinitions;
        }

        return fallbackDefinitions();
    }

    private static List<OrganizationTierDefinition> parseSplitDefinitions(TierConfigSnapshot snapshot) {
        List<OrganizationTierDefinition> definitions = new ArrayList<>();
        Set<String> ids = new HashSet<>();

        for (int index = 0; index < snapshot.ids().size(); index++) {
            String id = stringAt(snapshot.ids(), index).strip().toLowerCase(Locale.ROOT);
            String displayName = stringAt(snapshot.displayNames(), index).strip();
            String upgradeItemId = stringAt(snapshot.upgradeItemIds(), index).strip();
            int upgradeItemCount = intAt(snapshot.upgradeItemCounts(), index, 0);
            boolean freeUpgrade = upgradeItemId.isEmpty() && upgradeItemCount == 0;
            boolean itemCost = !upgradeItemId.isEmpty() && upgradeItemCount > 0;

            if (!id.matches("[a-z0-9_-]{1,32}")
                    || displayName.isEmpty()
                    || displayName.length() > 48
                    || !ids.add(id)) {
                continue;
            }

            if (!within(intAt(snapshot.maximumMembers(), index, -1), 2, 1000)
                    || !within(intAt(snapshot.treasurySlots(), index, -1), 9, 540)
                    || !within(intAt(snapshot.treasuryStackLimits(), index, -1), 1, 99)
                    || !within(intAt(snapshot.maximumActiveMissions(), index, -1), 1, 64)
                    || !within(intAt(snapshot.maximumStandards(), index, -1), 0, 128)
                    || !within(intAt(snapshot.maximumCustomRoles(), index, -1), 0, 64)
                    || !within(intAt(snapshot.requiredMembers(), index, -1), 0, 1000)
                    || upgradeItemId.length() > 128
                    || !within(upgradeItemCount, 0, 100000)
                    || !(freeUpgrade || itemCost)) {
                ids.remove(id);
                continue;
            }

            definitions.add(new OrganizationTierDefinition(
                    id,
                    displayName,
                    intAt(snapshot.maximumMembers(), index, 20),
                    intAt(snapshot.treasurySlots(), index, 54),
                    intAt(snapshot.treasuryStackLimits(), index, 64),
                    intAt(snapshot.maximumActiveMissions(), index, 32),
                    intAt(snapshot.maximumStandards(), index, 3),
                    intAt(snapshot.maximumCustomRoles(), index, 3),
                    intAt(snapshot.requiredMembers(), index, 0),
                    upgradeItemId,
                    upgradeItemCount
            ));
        }

        return List.copyOf(definitions);
    }

    private static List<OrganizationTierDefinition> parseLegacyDefinitions(List<String> entries) {
        List<OrganizationTierDefinition> definitions = new ArrayList<>();
        Set<String> ids = new HashSet<>();

        for (String entry : entries) {
            String[] parts = entry.split("\\|", -1);
            if (parts.length != 10) {
                continue;
            }

            String id = parts[0].strip().toLowerCase(Locale.ROOT);
            if (!ids.add(id)) {
                continue;
            }

            try {
                definitions.add(new OrganizationTierDefinition(
                        id,
                        parts[1].strip(),
                        Integer.parseInt(parts[2].strip()),
                        Integer.parseInt(parts[3].strip()),
                        64,
                        Integer.parseInt(parts[4].strip()),
                        Integer.parseInt(parts[5].strip()),
                        Integer.parseInt(parts[6].strip()),
                        Integer.parseInt(parts[7].strip()),
                        parts[8].strip(),
                        Integer.parseInt(parts[9].strip())
                ));
            } catch (NumberFormatException exception) {
                ids.remove(id);
            }
        }

        return List.copyOf(definitions);
    }

    private static List<OrganizationTierDefinition> fallbackDefinitions() {
        return List.of(new OrganizationTierDefinition(
                "founding",
                "Founding Guild",
                20,
                54,
                64,
                32,
                3,
                3,
                0,
                "",
                0
        ));
    }

    private static String stringAt(List<String> values, int index) {
        return index >= 0 && index < values.size() ? values.get(index) : "";
    }

    private static int intAt(List<Integer> values, int index, int fallback) {
        return index >= 0 && index < values.size() ? values.get(index) : fallback;
    }

    private static boolean within(int value, int minimum, int maximum) {
        return value >= minimum && value <= maximum;
    }

    private record TierConfigSnapshot(
            List<String> ids,
            List<String> displayNames,
            List<Integer> maximumMembers,
            List<Integer> treasurySlots,
            List<Integer> treasuryStackLimits,
            List<Integer> maximumActiveMissions,
            List<Integer> maximumStandards,
            List<Integer> maximumCustomRoles,
            List<Integer> requiredMembers,
            List<String> upgradeItemIds,
            List<Integer> upgradeItemCounts,
            List<String> legacyDefinitions
    ) {

        private static TierConfigSnapshot empty() {
            return new TierConfigSnapshot(
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of()
            );
        }

        private static TierConfigSnapshot create() {
            return new TierConfigSnapshot(
                    strings(Config.ORGANIZATION_TIER_IDS.get()),
                    strings(Config.ORGANIZATION_TIER_DISPLAY_NAMES.get()),
                    integers(Config.ORGANIZATION_TIER_MAXIMUM_MEMBERS.get()),
                    integers(Config.ORGANIZATION_TIER_TREASURY_SLOTS.get()),
                    integers(Config.ORGANIZATION_TIER_TREASURY_STACK_LIMITS.get()),
                    integers(Config.ORGANIZATION_TIER_MAXIMUM_ACTIVE_MISSIONS.get()),
                    integers(Config.ORGANIZATION_TIER_MAXIMUM_STANDARDS.get()),
                    integers(Config.ORGANIZATION_TIER_MAXIMUM_CUSTOM_ROLES.get()),
                    integers(Config.ORGANIZATION_TIER_REQUIRED_MEMBERS.get()),
                    strings(Config.ORGANIZATION_TIER_UPGRADE_ITEM_IDS.get()),
                    integers(Config.ORGANIZATION_TIER_UPGRADE_ITEM_COUNTS.get()),
                    strings(Config.ORGANIZATION_TIER_DEFINITIONS.get())
            );
        }

        private static List<String> strings(List<? extends String> values) {
            return values.stream()
                    .map(String::valueOf)
                    .toList();
        }

        private static List<Integer> integers(List<? extends Integer> values) {
            return values.stream()
                    .map(Integer::valueOf)
                    .toList();
        }
    }
}
