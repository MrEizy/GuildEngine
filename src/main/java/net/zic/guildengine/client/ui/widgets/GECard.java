package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.UIFrame;
import net.zic.guildengine.client.ui.GuildEngineTheme;

public final class GECard extends GEPanel {

    public GECard(UIFrame frame, int x, int y, int width, int height) {
        super(frame, x, y, width, height, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);
    }

    public GECard(UIFrame frame, int x, int y, int width, int height, boolean selected) {
        super(
                frame,
                x,
                y,
                width,
                height,
                selected ? GuildEngineTheme.PANEL_HOVERED : GuildEngineTheme.PANEL_RAISED,
                selected ? GuildEngineTheme.GOLD_DARK : GuildEngineTheme.BORDER
        );
    }
}
