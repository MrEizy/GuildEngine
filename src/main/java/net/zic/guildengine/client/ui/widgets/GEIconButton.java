package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;

public final class GEIconButton extends GEButton {

    public GEIconButton(UIFrame frame, int x, int y, int size, Component icon, Runnable action) {
        super(frame, x, y, size, size, icon, action);
    }

    public GEIconButton(UIFrame frame, int x, int y, int width, int height, Component icon, Runnable action) {
        super(frame, x, y, width, height, icon, action);
    }
}
