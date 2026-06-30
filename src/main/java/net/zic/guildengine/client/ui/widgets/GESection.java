package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiText;

public final class GESection extends GEPanel {

    public GESection(UIFrame frame, int x, int y, int width, int height, Component title) {
        super(frame, x, y, width, height, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);
        addChild(new UiText(frame, 8, 7, width - 16, 12, title, GuildEngineTheme.GOLD_MUTED, 0.76f));
    }
}
