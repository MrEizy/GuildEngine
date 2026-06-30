package net.zic.guildengine.client.ui.core;

import net.lucent.easygui.gui.UIFrame;
import net.zic.guildengine.client.ui.GuildEngineTheme;

public class GuildScreen extends GuildPanel {

    public GuildScreen(UIFrame frame, int width, int height) {
        super(frame, 0, 0, width, height, GuildEngineTheme.ROOT, GuildEngineTheme.BORDER_BRIGHT);
        GuildLayout.center(this, width, height);
    }
}
