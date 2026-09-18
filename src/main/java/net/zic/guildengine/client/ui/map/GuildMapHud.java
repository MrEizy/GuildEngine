package net.zic.guildengine.client.ui.map;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;

public final class GuildMapHud extends RenderableElement {

    private final GuildMapCanvas canvas;
    private boolean stacked;

    public GuildMapHud(UIFrame frame, int width, int height, GuildMapCanvas canvas) {
        super(frame, 0, 0);
        this.canvas = canvas;
        setWidth(width);
        setHeight(height);
    }

    public void resizeTo(int width, int height, boolean stacked) {
        setWidth(width);
        setHeight(height);
        this.stacked = stacked;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, getWidth(), getHeight(), GuildEngineTheme.ROOT);
        graphics.fill(0, getHeight() - 1, getWidth(), getHeight(), GuildEngineTheme.BORDER_BRIGHT);
        if (stacked) {
            graphics.fill(0, 27, getWidth(), 28, GuildEngineTheme.BORDER);
        }

        graphics.text(
                Minecraft.getInstance().font,
                Component.translatable("gui.guildengine.map.title").getVisualOrderText(),
                8,
                9,
                GuildEngineTheme.GOLD,
                true
        );

        String coordinates = canvas.cursorInside()
                ? canvas.cursorBlockX() + ", " + canvas.cursorBlockZ()
                : Math.round(canvas.camera().centerBlockX()) + ", " + Math.round(canvas.camera().centerBlockZ());
        String dimension = shortDimension(canvas.context().dimensionId());
        String status = coordinates + "  |  " + dimension + "  |  "
                + Math.round(canvas.camera().pixelsPerBlock() * 100.0D) + "%";
        graphics.text(
                Minecraft.getInstance().font,
                Component.literal(status).getVisualOrderText(),
                112,
                9,
                GuildEngineTheme.TEXT_MUTED,
                true
        );
    }

    private static String shortDimension(String dimensionId) {
        if (dimensionId == null || dimensionId.isBlank()) {
            return "";
        }
        int separator = dimensionId.indexOf(':');
        String value = separator >= 0 ? dimensionId.substring(separator + 1) : dimensionId;
        return value.replace('_', ' ');
    }
}
