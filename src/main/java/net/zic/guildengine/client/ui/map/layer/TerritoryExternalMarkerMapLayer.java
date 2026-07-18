package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.api.territory.map.TerritoryMapIcon;
import net.zic.guildengine.client.ui.map.TerritoryMapColors;
import net.zic.guildengine.client.ui.map.TerritoryMapLayer;
import net.zic.guildengine.client.ui.map.TerritoryMapLayerType;
import net.zic.guildengine.client.ui.map.TerritoryMapRenderContext;
import net.zic.guildengine.client.ui.map.TerritoryMapViewport;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class TerritoryExternalMarkerMapLayer implements TerritoryMapLayer {

    @Override
    public int priority() {
        return 600;
    }

    @Override
    public boolean visible(TerritoryMapRenderContext context) {
        return context.layerEnabled(TerritoryMapLayerType.WAYPOINTS)
                || context.layerEnabled(TerritoryMapLayerType.POIS);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, TerritoryMapRenderContext context) {
        if (context.layerEnabled(TerritoryMapLayerType.POIS)) {
            for (OrganizationDashboardPayload.TerritoryMapPoiView poi : context.pois()) {
                drawPoi(graphics, context, poi);
            }
        }
        if (context.layerEnabled(TerritoryMapLayerType.WAYPOINTS)) {
            for (OrganizationDashboardPayload.TerritoryMapWaypointView waypoint : context.waypoints()) {
                drawWaypoint(graphics, context, waypoint);
            }
        }
    }

    private void drawWaypoint(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            OrganizationDashboardPayload.TerritoryMapWaypointView waypoint
    ) {
        TerritoryMapViewport viewport = context.viewport();
        int centerX = viewport.blockPixelX(waypoint.x());
        int centerY = viewport.blockPixelY(waypoint.z());
        int color = TerritoryMapColors.opaque(waypoint.color());
        int radius = Math.max(3, Math.min(7, (int) Math.round(viewport.pixelsPerChunk() / 3.0D)));

        if (!viewport.intersects(centerX - radius, centerY - radius, centerX + radius + 1, centerY + radius + 1)) {
            return;
        }

        for (int offset = 0; offset <= radius; offset++) {
            int span = radius - offset;
            context.fillClipped(graphics, centerX - span, centerY - offset, centerX + span + 1, centerY - offset + 1, color);
            context.fillClipped(graphics, centerX - span, centerY + offset, centerX + span + 1, centerY + offset + 1, color);
        }
        context.fillClipped(graphics, centerX, centerY, centerX + 1, centerY + 1, 0xFFFFFFFF);
    }

    private void drawPoi(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            OrganizationDashboardPayload.TerritoryMapPoiView poi
    ) {
        TerritoryMapViewport viewport = context.viewport();
        int centerX = viewport.blockPixelX(poi.x());
        int centerY = viewport.blockPixelY(poi.z());
        int color = TerritoryMapColors.opaque(poi.color());
        int radius = Math.max(3, Math.min(7, (int) Math.round(viewport.pixelsPerChunk() / 3.0D)));

        if (!viewport.intersects(centerX - radius, centerY - radius, centerX + radius + 1, centerY + radius + 1)) {
            return;
        }

        TerritoryMapIcon icon = TerritoryMapIcon.fromId(poi.iconId());
        switch (icon) {
            case SECT, SETTLEMENT -> drawSquare(graphics, context, centerX, centerY, radius, color);
            case DUNGEON -> drawCross(graphics, context, centerX, centerY, radius, color);
            case QUEST -> drawRing(graphics, context, centerX, centerY, radius, color);
            case RESOURCE -> drawTriangle(graphics, context, centerX, centerY, radius, color);
            case EVENT -> drawBurst(graphics, context, centerX, centerY, radius, color);
            case POINT -> drawPoint(graphics, context, centerX, centerY, radius, color);
        }
    }

    private void drawSquare(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int centerX,
            int centerY,
            int radius,
            int color
    ) {
        context.fillClipped(graphics, centerX - radius, centerY - radius, centerX + radius + 1, centerY + radius + 1, color);
        context.fillClipped(graphics, centerX - radius + 2, centerY - radius + 2, centerX + radius - 1, centerY + radius - 1, 0xE0101720);
    }

    private void drawCross(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int centerX,
            int centerY,
            int radius,
            int color
    ) {
        context.fillClipped(graphics, centerX - 1, centerY - radius, centerX + 2, centerY + radius + 1, color);
        context.fillClipped(graphics, centerX - radius, centerY - 1, centerX + radius + 1, centerY + 2, color);
    }

    private void drawRing(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int centerX,
            int centerY,
            int radius,
            int color
    ) {
        context.fillClipped(graphics, centerX - radius, centerY - radius, centerX + radius + 1, centerY - radius + 2, color);
        context.fillClipped(graphics, centerX - radius, centerY + radius - 1, centerX + radius + 1, centerY + radius + 1, color);
        context.fillClipped(graphics, centerX - radius, centerY - radius, centerX - radius + 2, centerY + radius + 1, color);
        context.fillClipped(graphics, centerX + radius - 1, centerY - radius, centerX + radius + 1, centerY + radius + 1, color);
    }

    private void drawTriangle(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int centerX,
            int centerY,
            int radius,
            int color
    ) {
        for (int row = 0; row <= radius * 2; row++) {
            int span = row * radius / Math.max(1, radius * 2);
            context.fillClipped(
                    graphics,
                    centerX - span,
                    centerY - radius + row,
                    centerX + span + 1,
                    centerY - radius + row + 1,
                    color
            );
        }
    }

    private void drawBurst(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int centerX,
            int centerY,
            int radius,
            int color
    ) {
        drawCross(graphics, context, centerX, centerY, radius, color);
        for (int offset = -radius; offset <= radius; offset++) {
            context.fillClipped(graphics, centerX + offset, centerY + offset, centerX + offset + 1, centerY + offset + 1, color);
            context.fillClipped(graphics, centerX + offset, centerY - offset, centerX + offset + 1, centerY - offset + 1, color);
        }
    }

    private void drawPoint(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int centerX,
            int centerY,
            int radius,
            int color
    ) {
        context.fillClipped(graphics, centerX - radius, centerY - radius, centerX + radius + 1, centerY + radius + 1, color);
        context.fillClipped(graphics, centerX - radius + 2, centerY - radius + 2, centerX + radius - 1, centerY + radius - 1, 0xFFFFFFFF);
    }
}
