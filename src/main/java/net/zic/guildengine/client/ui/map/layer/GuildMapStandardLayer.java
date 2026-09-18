package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.map.GuildMapLayer;
import net.zic.guildengine.client.ui.map.GuildMapRenderContext;
import net.zic.guildengine.client.ui.widgets.EmblemDisplay;
import net.zic.guildengine.network.payload.GuildMapOverlayPayload;

public final class GuildMapStandardLayer implements GuildMapLayer {

    @Override
    public void render(GuiGraphicsExtractor graphics, GuildMapRenderContext context) {
        GuildMapOverlayPayload payload = context.overlay();
        if (!context.showStandards() || payload == null) {
            return;
        }

        for (GuildMapOverlayPayload.StandardView standard : payload.standards()) {
            int centerX = context.blockScreenX(standard.x() + 0.5D);
            int centerY = context.blockScreenY(standard.z() + 0.5D);
            int size = context.camera().pixelsPerBlock() >= 1.0D ? 13 : 9;
            int left = centerX - size / 2;
            int top = centerY - size / 2;
            if (left > context.width() || top > context.height() || left + size < 0 || top + size < 0) {
                continue;
            }

            graphics.fill(left - 1, top - 1, left + size + 1, top + size + 1, GuildEngineTheme.ROOT);
            EmblemDisplay.drawMarker(graphics, standard.emblem().toEmblem(), left, top, size);
            if (context.camera().pixelsPerBlock() >= 0.85D) {
                graphics.text(
                        Minecraft.getInstance().font,
                        net.minecraft.network.chat.Component.literal(standard.displayName()).getVisualOrderText(),
                        left + size + 3,
                        top + 1,
                        GuildEngineTheme.TEXT_PRIMARY,
                        true
                );
            }
        }
    }
}
