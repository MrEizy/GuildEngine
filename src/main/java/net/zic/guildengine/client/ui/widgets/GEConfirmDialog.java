package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiText;

public final class GEConfirmDialog extends GEPanel {

    public GEConfirmDialog(
            UIFrame frame,
            int x,
            int y,
            int width,
            Component title,
            Component message,
            Component cancelLabel,
            Component confirmLabel,
            Runnable cancelAction,
            Runnable confirmAction
    ) {
        super(frame, x, y, width, 118, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER_BRIGHT);
        addChild(new UiText(frame, 14, 13, width - 28, 14, title, GuildEngineTheme.GOLD, 0.92f));
        addChild(new UiText(frame, 14, 39, width - 28, 22, message, GuildEngineTheme.TEXT_MUTED, 0.72f));
        addChild(new GEButton(frame, width - 158, 82, 68, 22, cancelLabel, cancelAction));
        GEButton confirm = new GEButton(frame, width - 82, 82, 68, 22, confirmLabel, confirmAction).danger();
        addChild(confirm);
    }
}
