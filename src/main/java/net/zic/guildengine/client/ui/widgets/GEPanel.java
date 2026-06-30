package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.UIFrame;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.core.GuildPanel;

public class GEPanel extends GuildPanel {

    public GEPanel(UIFrame frame, int x, int y, int width, int height) {
        super(frame, x, y, width, height, GuildEngineTheme.PANEL, GuildEngineTheme.BORDER);
    }

    public GEPanel(UIFrame frame, int x, int y, int width, int height, int backgroundColor, int borderColor) {
        super(frame, x, y, width, height, backgroundColor, borderColor);
    }
}
