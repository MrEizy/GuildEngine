package net.zic.guildengine.client.ui.element;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.ui.core.GuildRenderer;

public class UiSurface extends RenderableElement {

    private final int backgroundColor;
    private final int borderColor;

    public UiSurface(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            int backgroundColor,
            int borderColor
    ) {
        super(frame, x, y);

        this.backgroundColor = backgroundColor;
        this.borderColor = borderColor;

        setWidth(width);
        setHeight(height);
    }

    @Override
    public void render(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        GuildRenderer.drawBox(graphics, getWidth(), getHeight(), backgroundColor, borderColor);
    }
}