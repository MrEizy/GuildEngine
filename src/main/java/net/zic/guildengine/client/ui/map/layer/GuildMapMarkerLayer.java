package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.map.GuildMapColors;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.map.GuildMapLayer;
import net.zic.guildengine.client.ui.map.GuildMapRenderContext;
import net.zic.guildengine.network.payload.GuildMapOverlayPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class GuildMapMarkerLayer implements GuildMapLayer {

    @Override
    public void render(GuiGraphicsExtractor graphics, GuildMapRenderContext context) {
        GuildMapOverlayPayload payload = context.overlay();
        if (payload == null) {
            return;
        }

        if (context.showWaypoints()) {
            for (OrganizationDashboardPayload.TerritoryMapWaypointView waypoint : payload.waypoints()) {
                drawMarker(graphics, context, waypoint.x(), waypoint.z(), waypoint.displayName(), waypoint.color(), true);
            }
        }
        if (context.showPois()) {
            for (OrganizationDashboardPayload.TerritoryMapPoiView poi : payload.pois()) {
                drawMarker(graphics, context, poi.x(), poi.z(), poi.label(), poi.color(), false);
            }
        }
    }

    private static void drawMarker(
            GuiGraphicsExtractor graphics,
            GuildMapRenderContext context,
            int blockX,
            int blockZ,
            String label,
            int color,
            boolean diamond
    ) {
        int x = context.blockScreenX(blockX + 0.5D);
        int y = context.blockScreenY(blockZ + 0.5D);
        int marker = GuildMapColors.opaque(color);
        if (x < -20 || y < -20 || x > context.width() + 20 || y > context.height() + 20) {
            return;
        }

        graphics.fill(x - 4, y - 4, x + 5, y + 5, GuildEngineTheme.ROOT);
        if (diamond) {
            graphics.fill(x - 2, y - 4, x + 3, y + 5, marker);
            graphics.fill(x - 4, y - 2, x + 5, y + 3, marker);
        } else {
            graphics.fill(x - 3, y - 3, x + 4, y + 4, marker);
            graphics.fill(x - 1, y - 5, x + 2, y + 6, GuildEngineTheme.TEXT_PRIMARY);
            graphics.fill(x - 5, y - 1, x + 6, y + 2, GuildEngineTheme.TEXT_PRIMARY);
        }

        if (context.camera().pixelsPerBlock() >= 1.25D && label != null && !label.isBlank()) {
            graphics.text(Minecraft.getInstance().font, net.minecraft.network.chat.Component.literal(label).getVisualOrderText(), x + 7, y - 4, GuildEngineTheme.TEXT_PRIMARY, true);
        }
    }
}
