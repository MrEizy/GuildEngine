package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.element.UiTextInput;

import java.util.function.Consumer;

public final class GETextField extends UiTextInput {

    public GETextField(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            Component placeholder,
            String initialValue,
            int maximumLength,
            Consumer<String> submitAction
    ) {
        super(frame, x, y, width, height, placeholder, initialValue, maximumLength, submitAction);
    }

    public GETextField(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            Component placeholder,
            String initialValue,
            int maximumLength,
            Consumer<String> submitAction,
            Runnable focusAction
    ) {
        super(frame, x, y, width, height, placeholder, initialValue, maximumLength, submitAction, focusAction);
    }
}
