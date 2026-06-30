package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiText;

public class GEEmptyState extends GEPanel {

    public GEEmptyState(UIFrame frame, int x, int y, int width, int height, Component message) {
        super(frame, x, y, width, height, 0x00000000, 0x00000000);
        addChild(new UiText(frame, 0, Math.max(0, (height - 12) / 2), width, 12, message,
                GuildEngineTheme.TEXT_MUTED, 0.82f).centered());
    }
}
