package net.zic.guildengine.client.ui.core;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public final class GuildRenderer {

    private GuildRenderer() {
    }

    public static void drawBorder(GuiGraphicsExtractor graphics, int width, int height, int color) {
        if ((color >>> 24) == 0 || width <= 0 || height <= 0) {
            return;
        }

        graphics.fill(0, 0, width, 1, color);
        graphics.fill(0, height - 1, width, height, color);
        graphics.fill(0, 0, 1, height, color);
        graphics.fill(width - 1, 0, width, height, color);
    }

    public static void drawBox(
            GuiGraphicsExtractor graphics,
            int width,
            int height,
            int backgroundColor,
            int borderColor
    ) {
        graphics.fill(0, 0, width, height, backgroundColor);
        drawBorder(graphics, width, height, borderColor);
    }

    public static void drawCenteredText(
            GuiGraphicsExtractor graphics,
            Component value,
            int width,
            int height,
            int color,
            boolean shadow
    ) {
        FormattedCharSequence sequence = value.getVisualOrderText();
        int textWidth = Minecraft.getInstance().font.width(sequence);
        int x = Math.max(3, (width - textWidth) / 2);
        int y = Math.max(3, (height - Minecraft.getInstance().font.lineHeight) / 2);

        graphics.text(Minecraft.getInstance().font, sequence, x, y, color, shadow);
    }
}
