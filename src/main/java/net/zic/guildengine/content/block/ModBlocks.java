package net.zic.guildengine.content.block;

import net.minecraft.world.level.block.SoundType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.zic.guildengine.GuildEngine;
import net.zic.guildengine.content.block.custom.OrganizationFlagBlock;

public class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(GuildEngine.MODID);

    public static final DeferredBlock<OrganizationFlagBlock> ORGANIZATION_FLAG =
            BLOCKS.registerBlock(
                    "organization_flag",
                    OrganizationFlagBlock::new,
                    properties -> properties
                            .destroyTime(2.0f)
                            .explosionResistance(8.0f)
                            .sound(SoundType.WOOL)
                            .noOcclusion()
            );

    private ModBlocks() {
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }

}
