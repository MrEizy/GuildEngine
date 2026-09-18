package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.map.GuildMapColors;
import net.zic.guildengine.client.ui.map.GuildMapLayer;
import net.zic.guildengine.client.ui.map.GuildMapRenderContext;
import net.zic.guildengine.network.payload.GuildMapOverlayPayload;

public final class GuildMapRegionLayer implements GuildMapLayer {

    @Override
    public void render(GuiGraphicsExtractor graphics, GuildMapRenderContext context) {
        GuildMapOverlayPayload payload = context.overlay();
        if (payload == null || payload.regions().isEmpty()) {
            return;
        }

        for (GuildMapOverlayPayload.RegionView region : payload.regions()) {
            int left = context.chunkLeft(region.minimumChunkX());
            int top = context.chunkTop(region.minimumChunkZ());
            int right = context.chunkRight(region.maximumChunkX());
            int bottom = context.chunkBottom(region.maximumChunkZ());
            if (right < 0 || bottom < 0 || left > context.width() || top > context.height()) {
                continue;
            }

            graphics.fill(left, top, right, bottom, GuildMapColors.withAlpha(region.fillColor(), region.fillAlpha()));
            int border = GuildMapColors.withAlpha(region.borderColor(), 155);
            graphics.fill(left, top, right, top + 1, border);
            graphics.fill(left, bottom - 1, right, bottom, border);
            graphics.fill(left, top, left + 1, bottom, border);
            graphics.fill(right - 1, top, right, bottom, border);

            if (context.camera().pixelsPerBlock() >= 0.5D && !region.label().isBlank()) {
                graphics.text(
                        Minecraft.getInstance().font,
                        Component.literal(region.label()).getVisualOrderText(),
                        Math.max(4, left + 4),
                        Math.max(4, top + 4),
                        GuildMapColors.opaque(region.borderColor()),
                        true
                );
            }
        }
    }
}
