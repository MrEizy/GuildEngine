package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiText;

public final class GEToast extends GEPanel {

    public GEToast(UIFrame frame, int x, int y, int width, Component message) {
        super(frame, x, y, width, 24, GuildEngineTheme.PANEL_HOVERED, GuildEngineTheme.GOLD_DARK);
        addChild(new UiText(frame, 8, 7, width - 16, 11, message, GuildEngineTheme.TEXT_PRIMARY, 0.72f));
    }
}
