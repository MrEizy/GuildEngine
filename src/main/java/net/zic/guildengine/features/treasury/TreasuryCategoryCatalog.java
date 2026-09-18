package net.zic.guildengine.features.treasury;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.zic.guildengine.config.Config;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class TreasuryCategoryCatalog {

    public static final String ALL_CATEGORY_ID = "all";
    public static final String OTHER_CATEGORY_ID = "other";
    public static final String WEAPONS_TOOLS_CATEGORY_ID = "weapons_tools";

    private static final TagKey<Item> VANILLA_ARROWS = TagKey.create(
            Registries.ITEM,
            Identifier.fromNamespaceAndPath("minecraft", "arrows")
    );

    private static CategoryConfigSnapshot cachedSnapshot = CategoryConfigSnapshot.empty();
    private static List<TreasuryCategoryDefinition> cachedDefinitions = List.of();

    private TreasuryCategoryCatalog() {
    }

    public static List<TreasuryCategoryDefinition> categories() {
        CategoryConfigSnapshot snapshot = CategoryConfigSnapshot.create();

        synchronized (TreasuryCategoryCatalog.class) {
            if (!snapshot.equals(cachedSnapshot)) {
                cachedSnapshot = snapshot;
                cachedDefinitions = parseDefinitions(snapshot);
            }
            return cachedDefinitions;
        }
    }

    public static String categoryIdFor(ItemStack stack) {
        if (stack.isEmpty()) {
            return OTHER_CATEGORY_ID;
        }

        List<TreasuryCategoryDefinition> definitions = categories();
        for (TreasuryCategoryDefinition definition : definitions) {
            for (TagKey<Item> tag : definition.tags()) {
                if (stack.is(tag)) {
                    return definition.id();
                }
            }
        }

        if (stack.is(VANILLA_ARROWS)
                && definitions.stream().anyMatch(definition -> WEAPONS_TOOLS_CATEGORY_ID.equals(definition.id()))) {
            return WEAPONS_TOOLS_CATEGORY_ID;
        }

        return OTHER_CATEGORY_ID;
    }

    private static List<TreasuryCategoryDefinition> parseDefinitions(CategoryConfigSnapshot snapshot) {
        List<TreasuryCategoryDefinition> definitions = new ArrayList<>();
        Set<String> ids = new HashSet<>();

        for (int index = 0; index < snapshot.ids().size(); index++) {
            String id = stringAt(snapshot.ids(), index).strip().toLowerCase(Locale.ROOT);
            String displayName = stringAt(snapshot.displayNames(), index).strip();
            List<TagKey<Item>> tags = tagsAt(snapshot.tags(), index);

            if (!id.matches("[a-z0-9_-]{1,32}")
                    || ALL_CATEGORY_ID.equals(id)
                    || OTHER_CATEGORY_ID.equals(id)
                    || displayName.isEmpty()
                    || displayName.length() > 32
                    || tags.isEmpty()
                    || !ids.add(id)) {
                continue;
            }

            definitions.add(new TreasuryCategoryDefinition(id, displayName, tags));
        }

        return List.copyOf(definitions);
    }

    private static String stringAt(List<String> values, int index) {
        return index >= 0 && index < values.size() ? values.get(index) : "";
    }

    private static List<TagKey<Item>> tagsAt(List<String> values, int index) {
        String value = stringAt(values, index);
        if (value.isBlank()) {
            return List.of();
        }

        List<TagKey<Item>> tags = new ArrayList<>();
        Set<Identifier> seen = new HashSet<>();
        for (String rawTag : value.split(",")) {
            String tag = rawTag.strip();
            if (tag.startsWith("#")) {
                tag = tag.substring(1).strip();
            }
            if (tag.isEmpty()) {
                continue;
            }

            try {
                Identifier id = Identifier.parse(tag);
                if (seen.add(id)) {
                    tags.add(TagKey.create(Registries.ITEM, id));
                }
            } catch (RuntimeException ignored) {
            }
        }

        return List.copyOf(tags);
    }

    private record CategoryConfigSnapshot(
            List<String> ids,
            List<String> displayNames,
            List<String> tags
    ) {

        private static CategoryConfigSnapshot empty() {
            return new CategoryConfigSnapshot(List.of(), List.of(), List.of());
        }

        private static CategoryConfigSnapshot create() {
            return new CategoryConfigSnapshot(
                    strings(Config.TREASURY_CATEGORY_IDS.get()),
                    strings(Config.TREASURY_CATEGORY_DISPLAY_NAMES.get()),
                    strings(Config.TREASURY_CATEGORY_TAGS.get())
            );
        }

        private static List<String> strings(List<? extends String> values) {
            return values.stream()
                    .map(String::valueOf)
                    .toList();
        }
    }
}
