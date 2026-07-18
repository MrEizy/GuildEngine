package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.ui.map.TerritoryMapColors;
import net.zic.guildengine.client.ui.map.TerritoryMapLayer;
import net.zic.guildengine.client.ui.map.TerritoryMapLayerType;
import net.zic.guildengine.client.ui.map.TerritoryMapRenderContext;
import net.zic.guildengine.client.ui.map.TerritoryMapViewport;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class TerritoryInfluenceHeatMapLayer implements TerritoryMapLayer {

    @Override
    public int priority() {
        return 120;
    }

    @Override
    public boolean visible(TerritoryMapRenderContext context) {
        return context.layerEnabled(TerritoryMapLayerType.INFLUENCE);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, TerritoryMapRenderContext context) {
        for (OrganizationDashboardPayload.TerritoryMapChunkView chunk : context.chunks()) {
            if ("NONE".equals(chunk.relationshipId()) || chunk.influenceStrength() <= 0) {
                continue;
            }
            drawHeatChunk(graphics, context, chunk);
        }
    }

    private void drawHeatChunk(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            OrganizationDashboardPayload.TerritoryMapChunkView chunk
    ) {
        TerritoryMapViewport viewport = context.viewport();
        int left = viewport.chunkLeft(chunk.chunkX());
        int top = viewport.chunkTop(chunk.chunkZ());
        int right = viewport.chunkRight(chunk.chunkX());
        int bottom = viewport.chunkBottom(chunk.chunkZ());
        if (!viewport.intersects(left, top, right, bottom)) {
            return;
        }

        int width = Math.max(1, right - left);
        int height = Math.max(1, bottom - top);
        int subdivisions = Math.max(1, Math.min(6, Math.min(width, height) / 3));
        int color = context.territoryColor(chunk);
        int northWest = cornerStrength(context, chunk, -1, -1);
        int northEast = cornerStrength(context, chunk, 1, -1);
        int southWest = cornerStrength(context, chunk, -1, 1);
        int southEast = cornerStrength(context, chunk, 1, 1);

        for (int cellZ = 0; cellZ < subdivisions; cellZ++) {
            double z = (cellZ + 0.5D) / subdivisions;
            int cellTop = top + cellZ * height / subdivisions;
            int cellBottom = top + (cellZ + 1) * height / subdivisions;
            for (int cellX = 0; cellX < subdivisions; cellX++) {
                double x = (cellX + 0.5D) / subdivisions;
                int cellLeft = left + cellX * width / subdivisions;
                int cellRight = left + (cellX + 1) * width / subdivisions;
                double north = northWest + (northEast - northWest) * x;
                double south = southWest + (southEast - southWest) * x;
                int strength = (int) Math.round(north + (south - north) * z);
                int alpha = Math.max(24, Math.min(178, 20 + strength * 158 / 1000));
                context.fillClipped(
                        graphics,
                        cellLeft,
                        cellTop,
                        cellRight,
                        cellBottom,
                        TerritoryMapColors.withAlpha(color, alpha)
                );
            }
        }
    }

    private int cornerStrength(
            TerritoryMapRenderContext context,
            OrganizationDashboardPayload.TerritoryMapChunkView chunk,
            int directionX,
            int directionZ
    ) {
        int total = chunk.influenceStrength() * 2;
        int count = 2;
        OrganizationDashboardPayload.TerritoryMapChunkView horizontal = context.chunkAt(
                chunk.chunkX() + directionX,
                chunk.chunkZ()
        );
        if (sameOrganization(chunk, horizontal)) {
            total += horizontal.influenceStrength();
            count++;
        }
        OrganizationDashboardPayload.TerritoryMapChunkView vertical = context.chunkAt(
                chunk.chunkX(),
                chunk.chunkZ() + directionZ
        );
        if (sameOrganization(chunk, vertical)) {
            total += vertical.influenceStrength();
            count++;
        }
        OrganizationDashboardPayload.TerritoryMapChunkView diagonal = context.chunkAt(
                chunk.chunkX() + directionX,
                chunk.chunkZ() + directionZ
        );
        if (sameOrganization(chunk, diagonal)) {
            total += diagonal.influenceStrength();
            count++;
        }
        return total / Math.max(1, count);
    }

    private static boolean sameOrganization(
            OrganizationDashboardPayload.TerritoryMapChunkView left,
            OrganizationDashboardPayload.TerritoryMapChunkView right
    ) {
        return right != null
                && !"NONE".equals(right.relationshipId())
                && left.organizationName().equals(right.organizationName());
    }

}
