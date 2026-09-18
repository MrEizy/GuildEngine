package net.zic.guildengine.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.zic.guildengine.config.ClientConfig;
import net.zic.guildengine.GuildEngine;
import net.zic.guildengine.client.map.GuildMapSession;
import net.zic.guildengine.client.screen.GuildMapScreen;
import net.zic.guildengine.client.ui.DashboardQuickAccessTarget;
import net.zic.guildengine.network.payload.RequestOrganizationDashboardPayload;
import org.lwjgl.glfw.GLFW;

public final class GuildEngineInputHandler {

    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(
            Identifier.fromNamespaceAndPath(GuildEngine.MODID, "dashboard")
    );

    public static final KeyMapping OPEN_DASHBOARD = new KeyMapping(
            "key.guildengine.open_dashboard",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            CATEGORY
    );

    public static final KeyMapping OPEN_MAP = new KeyMapping(
            "key.guildengine.open_map",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_M,
            CATEGORY
    );

    public static final KeyMapping OPEN_QUICK_PANEL = new KeyMapping(
            "key.guildengine.open_quick_panel",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            CATEGORY
    );

    private GuildEngineInputHandler() {
    }

    public static void registerBindings(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(OPEN_DASHBOARD);
        event.register(OPEN_MAP);
        event.register(OPEN_QUICK_PANEL);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        GuildMapSession.tick(minecraft);

        if (minecraft.player == null || minecraft.screen != null) {
            return;
        }

        while (OPEN_DASHBOARD.consumeClick()) {
            requestPanel(DashboardQuickAccessTarget.DASHBOARD);
        }

        while (OPEN_MAP.consumeClick()) {
            minecraft.setScreen(new GuildMapScreen());
        }

        while (OPEN_QUICK_PANEL.consumeClick()) {
            requestPanel(ClientConfig.QUICK_ACCESS_PANEL.get());
        }
    }

    private static void requestPanel(DashboardQuickAccessTarget target) {
        ClientPacketDistributor.sendToServer(
                RequestOrganizationDashboardPayload.openPanel(target.id())
        );
    }
}
