package net.zic.guildengine.client.ui.element;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.gui.GuiGraphicsExtractor;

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
        graphics.fill(0, 0, getWidth(), getHeight(), backgroundColor);

        if ((borderColor >>> 24) != 0) {
            graphics.fill(0, 0, getWidth(), 1, borderColor);
            graphics.fill(0, getHeight() - 1, getWidth(), getHeight(), borderColor);
            graphics.fill(0, 0, 1, getHeight(), borderColor);
            graphics.fill(getWidth() - 1, 0, getWidth(), getHeight(), borderColor);
        }
    }
}