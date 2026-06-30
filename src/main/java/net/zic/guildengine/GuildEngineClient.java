package net.zic.guildengine;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.zic.guildengine.client.input.GuildEngineInputHandler;
import net.zic.guildengine.client.render.OrganizationFlagBlockEntityRenderer;
import net.zic.guildengine.client.render.item.OrganizationTokenSpecialRenderer;
import net.zic.guildengine.content.block.ModBlockEntities;
import net.zic.guildengine.config.ClientConfig;
import net.zic.guildengine.network.handler.GuildEngineClientPayloadHandler;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.network.payload.OpenTerritoryFlagDashboardPayload;

@Mod(value = GuildEngine.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = GuildEngine.MODID, value = Dist.CLIENT)
public class GuildEngineClient {

    public GuildEngineClient(IEventBus modEventBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        modEventBus.addListener(this::registerClientPayloadHandlers);
        modEventBus.addListener(this::registerEntityRenderers);
        modEventBus.addListener(this::registerSpecialModelRenderers);
        modEventBus.addListener(GuildEngineInputHandler::registerBindings);
        NeoForge.EVENT_BUS.addListener(GuildEngineInputHandler::onClientTick);

        container.registerExtensionPoint(
                IConfigScreenFactory.class,
                ConfigurationScreen::new
        );
    }

    private void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
                ModBlockEntities.ORGANIZATION_FLAG.get(),
                OrganizationFlagBlockEntityRenderer::new
        );
    }

    private void registerSpecialModelRenderers(RegisterSpecialModelRendererEvent event) {
        event.register(
                Identifier.fromNamespaceAndPath(GuildEngine.MODID, "organization_token"),
                OrganizationTokenSpecialRenderer.Unbaked.CODEC
        );
    }

    private void registerClientPayloadHandlers(
            RegisterClientPayloadHandlersEvent event
    ) {
        event.register(
                OrganizationDashboardPayload.TYPE,
                GuildEngineClientPayloadHandler::handleOrganizationDashboard
        );

        event.register(
                OpenTerritoryFlagDashboardPayload.TYPE,
                GuildEngineClientPayloadHandler::handleOpenTerritoryFlagDashboard
        );
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {

    }
}