package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;
import net.zic.guildengine.client.ui.element.UiSurface;

/**
 * Shared bounded mouse-wheel and button scrolling behaviour for dashboard list surfaces.
 */
abstract class AbstractScrollableSurface extends UiSurface {

    protected int scrollOffset;

    protected AbstractScrollableSurface(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            int fillColor,
            int borderColor
    ) {
        super(frame, x, y, width, height, fillColor, borderColor);
        addEventListener(EasyEvents.GLOBAL_MOUSE_SCROLL_EVENT, this::onMouseScrolled);
    }

    protected final void scrollUp() {
        if (scrollOffset > 0) {
            scrollOffset--;
            refreshScrolledContent();
        }
    }

    protected final void scrollDown() {
        if (scrollOffset < maximumScrollOffset()) {
            scrollOffset++;
            refreshScrolledContent();
        }
    }

    protected abstract int maximumScrollOffset();

    protected abstract void refreshScrolledContent();

    private void onMouseScrolled(EasyEvent event) {
        if (!(event instanceof EasyMouseEvent mouseEvent)
                || !isPointBounded(mouseEvent.getMouseX(), mouseEvent.getMouseY())) {
            return;
        }

        if (mouseEvent.getScrollY() > 0.0D) {
            scrollUp();
        } else if (mouseEvent.getScrollY() < 0.0D) {
            scrollDown();
        }
    }
}
