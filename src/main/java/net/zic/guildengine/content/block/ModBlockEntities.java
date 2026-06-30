package net.zic.guildengine.content.block;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.zic.guildengine.GuildEngine;
import net.zic.guildengine.content.block.custom.OrganizationFlagBlockEntity;

import java.util.function.Supplier;

public final class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, GuildEngine.MODID);

    public static final Supplier<BlockEntityType<OrganizationFlagBlockEntity>> ORGANIZATION_FLAG =
            BLOCK_ENTITY_TYPES.register(
                    "organization_flag",
                    () -> new BlockEntityType<>(
                            OrganizationFlagBlockEntity::new,
                            ModBlocks.ORGANIZATION_FLAG.get()
                    )
            );

    private ModBlockEntities() {
    }

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITY_TYPES.register(eventBus);
    }
}