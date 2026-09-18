package net.zic.guildengine.client.ui.map;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;

public final class GuildMapHud extends RenderableElement {

    private final GuildMapCanvas canvas;

    public GuildMapHud(UIFrame frame, int width, int height, GuildMapCanvas canvas) {
        super(frame, 0, 0);
        this.canvas = canvas;
        setWidth(width);
        setHeight(height);
    }

    public void resizeTo(int width, int height) {
        setWidth(width);
        setHeight(height);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, getWidth(), getHeight(), GuildEngineTheme.ROOT);
        graphics.fill(0, getHeight() - 1, getWidth(), getHeight(), GuildEngineTheme.BORDER_BRIGHT);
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
        String dimension = canvas.context().dimensionId();
        String status = coordinates + "  |  " + dimension + "  |  " + Math.round(canvas.camera().pixelsPerBlock() * 100.0D) + "%";
        graphics.text(
                Minecraft.getInstance().font,
                Component.literal(status).getVisualOrderText(),
                112,
                9,
                GuildEngineTheme.TEXT_MUTED,
                true
        );
    }
}
