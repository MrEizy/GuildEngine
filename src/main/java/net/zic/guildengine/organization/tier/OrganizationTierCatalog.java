package net.zic.guildengine.organization.tier;

import net.zic.guildengine.Config;
import net.zic.guildengine.organization.Organization;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public final class OrganizationTierCatalog {

    private static List<String> cachedEntries = List.of();
    private static List<OrganizationTierDefinition> cachedDefinitions = List.of();

    private OrganizationTierCatalog() {
    }

    public static List<OrganizationTierDefinition> tiers() {
        List<String> entries = Config.ORGANIZATION_TIER_DEFINITIONS.get().stream()
                .map(String::valueOf)
                .toList();

        synchronized (OrganizationTierCatalog.class) {
            if (!entries.equals(cachedEntries)) {
                cachedEntries = entries;
                cachedDefinitions = parseDefinitions(entries);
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

    private static List<OrganizationTierDefinition> parseDefinitions(List<String> entries) {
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

        if (!definitions.isEmpty()) {
            return List.copyOf(definitions);
        }

        return List.of(new OrganizationTierDefinition(
                "founding",
                "Founding Guild",
                20,
                54,
                32,
                3,
                3,
                0,
                "",
                0
        ));
    }
}
