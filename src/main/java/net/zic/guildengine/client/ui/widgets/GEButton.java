package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.element.UiButton;

public class GEButton extends UiButton {

    public GEButton(UIFrame frame, int x, int y, int width, int height, String label, Runnable action) {
        super(frame, x, y, width, height, label, action);
    }

    public GEButton(UIFrame frame, int x, int y, int width, int height, Component label, Runnable action) {
        super(frame, x, y, width, height, label, action);
    }

    public GEButton danger() {
        setDanger(true);
        return this;
    }

    public GEButton disabled() {
        setDisabled(true);
        return this;
    }

    public GEButton selected() {
        setSelected(true);
        return this;
    }
}
