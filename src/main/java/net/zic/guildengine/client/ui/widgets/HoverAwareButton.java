package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.elements.built_in.EasyButton;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;

public abstract class HoverAwareButton extends EasyButton {

    protected HoverAwareButton(UIFrame frame, int x, int y) {
        super(frame, x, y);

        addEventListener(
                EasyEvents.GLOBAL_MOUSE_MOVE_EVENT,
                this::onGlobalMouseMove
        );
    }

    private void onGlobalMouseMove(EasyEvent event) {
        if (!(event instanceof EasyMouseEvent mouseEvent)) {
            return;
        }

        boolean hovered = containsTarget(mouseEvent.getTarget());

        setHovered(hovered);

        if (!hovered && isPressed()) {
            setPressed(false);
        }
    }


    private boolean containsTarget(RenderableElement target) {
        RenderableElement current = target;

        while (current != null) {
            if (current == this) {
                return true;
            }

            current = current.getParent();
        }

        return false;
    }
}
