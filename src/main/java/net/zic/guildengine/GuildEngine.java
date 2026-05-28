package net.zic.guildengine;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.zic.guildengine.common.block.ModBlockEntities;
import net.zic.guildengine.common.block.ModBlocks;
import net.zic.guildengine.common.item.ModItems;
import net.zic.guildengine.gameplay.OrganizationCombatEvents;
import net.zic.guildengine.gameplay.OrganizationFlagProtectionEvents;
import net.zic.guildengine.gameplay.TerritoryEntryEvents;
import net.zic.guildengine.gameplay.MissionProgressEvents;
import net.zic.guildengine.network.GuildEngineNetwork;
import org.slf4j.Logger;

@Mod(GuildEngine.MODID)
public class GuildEngine {

    public static final String MODID = "guildengine";
    public static final Logger LOGGER = LogUtils.getLogger();

    public GuildEngine(IEventBus modEventBus, ModContainer modContainer) {
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModBlockEntities.register(modEventBus);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(GuildEngineNetwork::registerPayloads);

        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.addListener(OrganizationCombatEvents::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(OrganizationFlagProtectionEvents::onBreakBlock);
        NeoForge.EVENT_BUS.addListener(OrganizationFlagProtectionEvents::onPlaceBlock);
        NeoForge.EVENT_BUS.addListener(TerritoryEntryEvents::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(MissionProgressEvents::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(MissionProgressEvents::onPlayerTick);

        modContainer.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("Guild Engine loaded.");
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("Guild Engine online.");
    }
}
