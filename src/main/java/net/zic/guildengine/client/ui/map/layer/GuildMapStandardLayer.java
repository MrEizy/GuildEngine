package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.map.GuildMapColors;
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
            double zoom = context.camera().pixelsPerBlock();
            int size = zoom >= 2.0D ? 19 : zoom >= 0.8D ? 13 : 9;
            int left = centerX - size / 2;
            int top = centerY - size / 2;
            if (left > context.width() || top > context.height() || left + size < 0 || top + size < 0) {
                continue;
            }

            int relation = GuildMapColors.withAlpha(GuildMapColors.relationColor(standard.relationshipId()), 235);
            graphics.fill(left - 2, top - 2, left + size + 2, top + size + 2, GuildEngineTheme.ROOT);
            graphics.fill(left - 1, top - 1, left + size + 1, top, relation);
            graphics.fill(left - 1, top + size, left + size + 1, top + size + 1, relation);
            graphics.fill(left - 1, top, left, top + size, relation);
            graphics.fill(left + size, top, left + size + 1, top + size, relation);
            EmblemDisplay.drawMarker(graphics, standard.emblem().toEmblem(), left, top, size);

            var font = Minecraft.getInstance().font;
            if (zoom >= 1.5D) {
                graphics.text(font, Component.literal(standard.organizationName()).getVisualOrderText(),
                        left + size + 4, top - 2, GuildEngineTheme.TEXT_PRIMARY, true);
                graphics.text(font, Component.literal(standard.displayName()).getVisualOrderText(),
                        left + size + 4, top + 8, GuildEngineTheme.TEXT_MUTED, true);
            } else if (zoom >= 0.7D) {
                graphics.text(font, Component.literal(standard.displayName()).getVisualOrderText(),
                        left + size + 3, top + 1, GuildEngineTheme.TEXT_PRIMARY, true);
            }
        }
    }
}
