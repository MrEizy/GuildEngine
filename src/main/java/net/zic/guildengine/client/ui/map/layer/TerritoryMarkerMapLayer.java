package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.map.TerritoryMapLayer;
import net.zic.guildengine.client.ui.map.TerritoryMapLayerType;
import net.zic.guildengine.client.ui.map.TerritoryMapRenderContext;
import net.zic.guildengine.client.ui.map.TerritoryMapViewport;
import net.zic.guildengine.client.ui.widgets.EmblemDisplay;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TerritoryMarkerMapLayer implements TerritoryMapLayer {

    @Override
    public int priority() {
        return 500;
    }

    @Override
    public boolean visible(TerritoryMapRenderContext context) {
        return context.layerEnabled(TerritoryMapLayerType.STANDARDS);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, TerritoryMapRenderContext context) {
        List<OrganizationDashboardPayload.TerritoryMapChunkView> standards = context.chunks().stream()
                .filter(OrganizationDashboardPayload.TerritoryMapChunkView::anchorChunk)
                .toList();
        if (context.viewport().pixelsPerChunk() >= 14.0D) {
            for (OrganizationDashboardPayload.TerritoryMapChunkView chunk : standards) {
                drawStandard(graphics, context, chunk);
            }
            return;
        }
        drawClusters(graphics, context, standards);
    }

    private void drawClusters(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            List<OrganizationDashboardPayload.TerritoryMapChunkView> standards
    ) {
        TerritoryMapViewport viewport = context.viewport();
        int bucketSize = viewport.pixelsPerChunk() <= 10.0D ? 18 : 15;
        Map<Long, List<OrganizationDashboardPayload.TerritoryMapChunkView>> clusters = new HashMap<>();
        for (OrganizationDashboardPayload.TerritoryMapChunkView chunk : standards) {
            int centerX = viewport.chunkCenterX(chunk.chunkX());
            int centerY = viewport.chunkCenterY(chunk.chunkZ());
            if (!viewport.intersects(centerX - 8, centerY - 8, centerX + 9, centerY + 9)) {
                continue;
            }
            int bucketX = Math.floorDiv(centerX, bucketSize);
            int bucketY = Math.floorDiv(centerY, bucketSize);
            clusters.computeIfAbsent(clusterKey(bucketX, bucketY), ignored -> new ArrayList<>()).add(chunk);
        }

        for (List<OrganizationDashboardPayload.TerritoryMapChunkView> cluster : clusters.values()) {
            if (cluster.size() == 1) {
                drawStandard(graphics, context, cluster.getFirst());
            } else {
                drawCluster(graphics, context, cluster);
            }
        }
    }

    private void drawCluster(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            List<OrganizationDashboardPayload.TerritoryMapChunkView> cluster
    ) {
        TerritoryMapViewport viewport = context.viewport();
        int centerX = 0;
        int centerY = 0;
        for (OrganizationDashboardPayload.TerritoryMapChunkView chunk : cluster) {
            centerX += viewport.chunkCenterX(chunk.chunkX());
            centerY += viewport.chunkCenterY(chunk.chunkZ());
        }
        centerX /= cluster.size();
        centerY /= cluster.size();
        int size = 13;
        int left = centerX - size / 2;
        int top = centerY - size / 2;
        context.fillClipped(graphics, left, top, left + size, top + size, 0xE0101720);
        context.fillClipped(graphics, left, top, left + size, top + 1, GuildEngineTheme.GOLD);
        context.fillClipped(graphics, left, top + size - 1, left + size, top + size, GuildEngineTheme.GOLD);
        context.fillClipped(graphics, left, top, left + 1, top + size, GuildEngineTheme.GOLD);
        context.fillClipped(graphics, left + size - 1, top, left + size, top + size, GuildEngineTheme.GOLD);

        var sequence = Component.literal(Integer.toString(cluster.size())).getVisualOrderText();
        int textX = centerX - Minecraft.getInstance().font.width(sequence) / 2;
        int textY = centerY - Minecraft.getInstance().font.lineHeight / 2;
        graphics.text(Minecraft.getInstance().font, sequence, textX, textY, GuildEngineTheme.TEXT_PRIMARY, true);
    }

    private void drawStandard(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            OrganizationDashboardPayload.TerritoryMapChunkView chunk
    ) {
        TerritoryMapViewport viewport = context.viewport();
        int centerX = viewport.chunkCenterX(chunk.chunkX());
        int centerY = viewport.chunkCenterY(chunk.chunkZ());
        int markerSize = Math.max(5, Math.min(19, viewport.chunkPixelSize() - 2));
        int markerX = centerX - markerSize / 2;
        int markerY = centerY - markerSize / 2;

        if (markerX >= 0
                && markerY >= 0
                && markerX + markerSize <= viewport.width()
                && markerY + markerSize <= viewport.height()) {
            EmblemDisplay.drawMarker(graphics, chunk.emblem().toEmblem(), markerX, markerY, markerSize);
        }
    }

    private static long clusterKey(int x, int y) {
        return ((long) x << 32) ^ (y & 0xFFFFFFFFL);
    }
}
