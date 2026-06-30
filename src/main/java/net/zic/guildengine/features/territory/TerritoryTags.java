package net.zic.guildengine.features.territory;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.zic.guildengine.GuildEngine;

public final class TerritoryTags {

    public static final TagKey<Block> ORGANIZATION_STANDARDS = TagKey.create(
            Registries.BLOCK,
            Identifier.fromNamespaceAndPath(GuildEngine.MODID, "organization_standards")
    );

    private TerritoryTags() {
    }
}
