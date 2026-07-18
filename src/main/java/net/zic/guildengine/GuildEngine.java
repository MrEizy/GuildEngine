package net.zic.guildengine;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.zic.guildengine.content.block.ModBlockEntities;
import net.zic.guildengine.content.block.ModBlocks;
import net.zic.guildengine.content.item.ModItems;
import net.zic.guildengine.content.commands.GuildEngineCommands;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.service.OrganizationCombatEvents;
import net.zic.guildengine.service.OrganizationFlagProtectionEvents;
import net.zic.guildengine.service.TerritoryEntryEvents;
import net.zic.guildengine.service.TerritoryMapExplorationEvents;
import net.zic.guildengine.service.TerritoryMapTerrainEvents;
import net.zic.guildengine.service.MissionProgressEvents;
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
        NeoForge.EVENT_BUS.addListener(GuildEngineCommands::register);
        NeoForge.EVENT_BUS.addListener(OrganizationCombatEvents::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(OrganizationFlagProtectionEvents::onBreakBlock);
        NeoForge.EVENT_BUS.addListener(OrganizationFlagProtectionEvents::onPlaceBlock);
        NeoForge.EVENT_BUS.addListener(TerritoryEntryEvents::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(TerritoryMapExplorationEvents::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(TerritoryMapTerrainEvents::onPlaceBlock);
        NeoForge.EVENT_BUS.addListener(TerritoryMapTerrainEvents::onBreakBlock);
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
