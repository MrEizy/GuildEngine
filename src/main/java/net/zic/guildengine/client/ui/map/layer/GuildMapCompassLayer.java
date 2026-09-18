package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.map.GuildMapLayer;
import net.zic.guildengine.client.ui.map.GuildMapRenderContext;

public final class GuildMapCompassLayer implements GuildMapLayer {

    @Override
    public void render(GuiGraphicsExtractor graphics, GuildMapRenderContext context) {
        int centerX = context.width() - 25;
        int centerY = context.height() - 25;
        if (centerX < 20 || centerY < 20) {
            return;
        }

        int backing = 0xB0000000;
        graphics.fill(centerX - 15, centerY - 15, centerX + 16, centerY + 16, backing);
        graphics.fill(centerX, centerY - 8, centerX + 1, centerY + 9, GuildEngineTheme.BORDER_BRIGHT);
        graphics.fill(centerX - 8, centerY, centerX + 9, centerY + 1, GuildEngineTheme.BORDER_BRIGHT);
        graphics.fill(centerX - 1, centerY - 10, centerX + 2, centerY - 6, GuildEngineTheme.GOLD);

        var font = Minecraft.getInstance().font;
        graphics.text(font, Component.literal("N").getVisualOrderText(), centerX - 3, centerY - 14, GuildEngineTheme.GOLD, true);
        graphics.text(font, Component.literal("S").getVisualOrderText(), centerX - 3, centerY + 7, GuildEngineTheme.TEXT_MUTED, true);
        graphics.text(font, Component.literal("W").getVisualOrderText(), centerX - 14, centerY - 4, GuildEngineTheme.TEXT_MUTED, true);
        graphics.text(font, Component.literal("E").getVisualOrderText(), centerX + 8, centerY - 4, GuildEngineTheme.TEXT_MUTED, true);
    }
}
