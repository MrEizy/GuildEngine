package net.zic.guildengine.common.item;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.zic.guildengine.GuildEngine;
import net.zic.guildengine.common.block.ModBlocks;
import net.zic.guildengine.common.item.custom.OrganizationTokenItem;

public class ModItems {

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(GuildEngine.MODID);

    public static final DeferredItem<BlockItem> ORGANIZATION_FLAG =
            ITEMS.registerSimpleBlockItem(ModBlocks.ORGANIZATION_FLAG);

    public static final DeferredItem<OrganizationTokenItem> ORGANIZATION_TOKEN =
            ITEMS.registerItem("organization_token", OrganizationTokenItem::new);

    private ModItems() {
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }

}
