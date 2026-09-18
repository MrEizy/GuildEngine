package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.map.GuildMapColors;
import net.zic.guildengine.client.ui.map.GuildMapLayer;
import net.zic.guildengine.client.ui.map.GuildMapRenderContext;
import net.zic.guildengine.network.payload.GuildMapOverlayPayload;

import java.util.HashMap;
import java.util.Map;

public final class GuildMapInfluenceLayer implements GuildMapLayer {

    @Override
    public void render(GuiGraphicsExtractor graphics, GuildMapRenderContext context) {
        GuildMapOverlayPayload payload = context.overlay();
        if (!context.showInfluence() || payload == null) {
            return;
        }

        Map<String, GuildMapOverlayPayload.StandardView> standards = new HashMap<>();
        for (GuildMapOverlayPayload.StandardView standard : payload.standards()) {
            standards.put(standard.anchorId(), standard);
        }

        for (GuildMapOverlayPayload.ChunkOverlayView chunk : payload.chunks()) {
            int left = context.chunkLeft(chunk.chunkX());
            int top = context.chunkTop(chunk.chunkZ());
            int right = context.chunkRight(chunk.chunkX());
            int bottom = context.chunkBottom(chunk.chunkZ());
            if (right < 0 || bottom < 0 || left > context.width() || top > context.height()) {
                continue;
            }

            GuildMapOverlayPayload.StandardView standard = standards.get(chunk.anchorId());
            int pixelSize = Math.max(Math.abs(right - left), Math.abs(bottom - top));
            int subdivisions = pixelSize >= 28 ? 4 : pixelSize >= 12 ? 2 : 1;
            if (standard == null || subdivisions == 1) {
                int alpha = 8 + chunk.influenceStrength() * 78 / 1000;
                graphics.fill(left, top, right, bottom,
                        GuildMapColors.withAlpha(GuildMapColors.territoryColor(chunk), alpha));
                continue;
            }

            drawGradient(graphics, context, chunk, standard, subdivisions);
        }
    }

    private static void drawGradient(
            GuiGraphicsExtractor graphics,
            GuildMapRenderContext context,
            GuildMapOverlayPayload.ChunkOverlayView chunk,
            GuildMapOverlayPayload.StandardView standard,
            int subdivisions
    ) {
        double cellBlocks = 16.0D / subdivisions;
        double radiusBlocks = Math.max(8.0D, (standard.radiusChunks() + 0.65D) * 16.0D);
        int color = GuildMapColors.territoryColor(chunk);

        for (int localZ = 0; localZ < subdivisions; localZ++) {
            for (int localX = 0; localX < subdivisions; localX++) {
                double worldX = chunk.chunkX() * 16.0D + (localX + 0.5D) * cellBlocks;
                double worldZ = chunk.chunkZ() * 16.0D + (localZ + 0.5D) * cellBlocks;
                double distance = Math.max(Math.abs(worldX - standard.x()), Math.abs(worldZ - standard.z()));
                double strength = Math.max(0.0D, Math.min(1.0D, 1.0D - distance / radiusBlocks));
                strength = strength * strength * (3.0D - 2.0D * strength);
                int alpha = 6 + (int) Math.round(strength * 92.0D);

                int left = context.blockScreenX(chunk.chunkX() * 16.0D + localX * cellBlocks);
                int top = context.blockScreenY(chunk.chunkZ() * 16.0D + localZ * cellBlocks);
                int right = context.blockScreenX(chunk.chunkX() * 16.0D + (localX + 1) * cellBlocks);
                int bottom = context.blockScreenY(chunk.chunkZ() * 16.0D + (localZ + 1) * cellBlocks);
                graphics.fill(left, top, right, bottom, GuildMapColors.withAlpha(color, alpha));
            }
        }
    }
}
