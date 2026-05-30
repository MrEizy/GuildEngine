package net.zic.guildengine.treasury;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.util.List;

public record TreasuryCategoryDefinition(
        String id,
        String displayName,
        List<TagKey<Item>> tags
) {
}
