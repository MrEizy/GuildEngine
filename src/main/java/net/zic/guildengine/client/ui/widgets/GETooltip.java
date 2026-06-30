package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiText;

public final class GETooltip extends GEPanel {

    public GETooltip(UIFrame frame, int x, int y, int width, Component text) {
        super(frame, x, y, width, 22, GuildEngineTheme.PANEL_HOVERED, GuildEngineTheme.BORDER_BRIGHT);
        addChild(new UiText(frame, 6, 6, width - 12, 10, text, GuildEngineTheme.TEXT_PRIMARY, 0.66f));
    }
}
