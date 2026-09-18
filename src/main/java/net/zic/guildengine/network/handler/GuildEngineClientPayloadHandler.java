package net.zic.guildengine.network.handler;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.zic.guildengine.client.map.GuildMapOverlayState;
import net.zic.guildengine.client.map.GuildMapSession;
import net.zic.guildengine.client.screen.OrganizationDashboardScreen;
import net.zic.guildengine.client.ui.DashboardTab;
import net.zic.guildengine.network.payload.GuildMapOverlayPayload;
import net.zic.guildengine.network.payload.GuildMapWorldIdentityPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.network.payload.OpenTerritoryFlagDashboardPayload;

public final class GuildEngineClientPayloadHandler {

    private GuildEngineClientPayloadHandler() {
    }

    public static void handleGuildMapWorldIdentity(
            GuildMapWorldIdentityPayload payload,
            IPayloadContext context
    ) {
        GuildMapSession.applyWorldIdentity(payload.worldId());
    }

    public static void handleGuildMapOverlay(
            GuildMapOverlayPayload payload,
            IPayloadContext context
    ) {
        GuildMapOverlayState.apply(payload);
    }

    public static void handleOpenTerritoryFlagDashboard(
            OpenTerritoryFlagDashboardPayload payload,
            IPayloadContext context
    ) {
        Minecraft.getInstance().setScreen(
                new OrganizationDashboardScreen(
                        payload.dashboard(),
                        DashboardTab.TERRITORY,
                        payload.anchorId()
                )
        );
    }

    public static void handleOrganizationDashboard(
            OrganizationDashboardPayload payload,
            IPayloadContext context
    ) {
        GuildMapOverlayState.invalidate();
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.screen instanceof OrganizationDashboardScreen dashboard) {
            dashboard.applyPayload(payload);
            return;
        }

        if (payload.openScreen()) {
            minecraft.setScreen(
                    new OrganizationDashboardScreen(payload)
            );
        }
    }
}
