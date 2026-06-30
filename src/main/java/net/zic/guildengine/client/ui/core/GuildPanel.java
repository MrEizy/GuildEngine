package net.zic.guildengine.client.ui.core;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.widgets.GEText;

public class GuildPanel extends RenderableElement {

    protected final UIFrame frame;
    private final int backgroundColor;
    private final int borderColor;

    public GuildPanel(UIFrame frame, int x, int y, int width, int height) {
        this(frame, x, y, width, height, GuildEngineTheme.PANEL, GuildEngineTheme.BORDER);
    }

    public GuildPanel(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            int backgroundColor,
            int borderColor
    ) {
        super(frame, x, y);
        this.frame = frame;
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

    protected GEText title(int x, int y, int width, Component text) {
        GEText label = new GEText(frame, x, y, width, 12, text, GuildEngineTheme.GOLD_MUTED, 0.78f);
        addChild(label);
        return label;
    }

    protected GEText muted(int x, int y, int width, Component text, float scale) {
        GEText label = new GEText(frame, x, y, width, 11, text, GuildEngineTheme.TEXT_MUTED, scale);
        addChild(label);
        return label;
    }
}
