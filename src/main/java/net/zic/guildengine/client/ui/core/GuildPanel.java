package net.zic.guildengine.client.ui.core;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;

public class GuildPanel extends UiSurface {

    protected final UIFrame frame;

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
        super(frame, x, y, width, height, backgroundColor, borderColor);
        this.frame = frame;
    }

    protected UiText title(int x, int y, int width, Component text) {
        UiText label = new UiText(frame, x, y, width, 12, text, GuildEngineTheme.GOLD_MUTED, 0.78f);
        addChild(label);
        return label;
    }

    protected UiText muted(int x, int y, int width, Component text, float scale) {
        UiText label = new UiText(frame, x, y, width, 11, text, GuildEngineTheme.TEXT_MUTED, scale);
        addChild(label);
        return label;
    }
}
