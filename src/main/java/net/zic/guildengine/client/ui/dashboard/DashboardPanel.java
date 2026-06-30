package net.zic.guildengine.client.ui.dashboard;

import net.lucent.easygui.gui.UIFrame;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.widgets.GEPanel;

public class DashboardPanel extends GEPanel {

    public static final int X = 8;
    public static final int Y = 84;
    public static final int WIDTH = GuildEngineTheme.DASHBOARD_WIDTH - 16;
    public static final int HEIGHT = 258;

    public DashboardPanel(UIFrame frame) {
        super(frame, X, Y, WIDTH, HEIGHT, GuildEngineTheme.PANEL, GuildEngineTheme.BORDER);
    }
}
