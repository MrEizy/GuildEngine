package net.zic.guildengine.client.ui.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;

import java.util.function.IntConsumer;

public final class GEStepSlider extends GEPanel {

    private static final int BUTTON_WIDTH = 18;
    private static final int BUTTON_HEIGHT = 16;

    private static final int TRACK_LEFT = 27;
    private static final int TRACK_RIGHT_PADDING = 27;
    private static final int TRACK_TOP = 7;
    private static final int TRACK_HEIGHT = 6;

    private static final int KNOB_WIDTH = 7;
    private static final int KNOB_HEIGHT = 14;

    private final int minimum;
    private final int maximum;
    private final int step;
    private final IntConsumer changed;
    private final GEButton decreaseButton;
    private final GEButton increaseButton;

    private int value;
    private boolean dragging;

    public GEStepSlider(
            UIFrame frame,
            int x,
            int y,
            int width,
            int value,
            int minimum,
            int maximum,
            int step,
            IntConsumer changed
    ) {
        super(frame, x, y, width, 20, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);

        this.minimum = Math.min(minimum, maximum);
        this.maximum = Math.max(minimum, maximum);
        this.step = Math.max(1, Math.abs(step));
        this.changed = changed;
        this.value = snapAndClamp(value);

        this.decreaseButton = new GEButton(
                frame,
                2,
                2,
                BUTTON_WIDTH,
                BUTTON_HEIGHT,
                Component.translatable("gui.guildengine.control.decrease"),
                () -> setValue(this.value - modifiedStep())
        );

        this.increaseButton = new GEButton(
                frame,
                width - BUTTON_WIDTH - 2,
                2,
                BUTTON_WIDTH,
                BUTTON_HEIGHT,
                Component.translatable("gui.guildengine.control.increase"),
                () -> setValue(this.value + modifiedStep())
        );

        addChild(decreaseButton);
        addChild(increaseButton);

        addEventListener(EasyEvents.GLOBAL_MOUSE_DOWN_EVENT, this::onMouseDown);
        addEventListener(EasyEvents.GLOBAL_MOUSE_DRAG_EVENT, this::onMouseDragged);
        addEventListener(EasyEvents.GLOBAL_MOUSE_UP_EVENT, this::onMouseUp);
    }

    public void setValue(int value) {
        int next = snapAndClamp(value);

        if (next == this.value) {
            return;
        }

        this.value = next;

        if (changed != null) {
            changed.accept(next);
        }
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        int trackLeft = TRACK_LEFT;
        int trackRight = getWidth() - TRACK_RIGHT_PADDING;
        int trackBottom = TRACK_TOP + TRACK_HEIGHT;
        int knobCenterX = knobCenterX(trackLeft, trackRight);
        int knobLeft = knobCenterX - KNOB_WIDTH / 2;
        int knobTop = (getHeight() - KNOB_HEIGHT) / 2;

        graphics.fill(
                trackLeft,
                TRACK_TOP,
                trackRight,
                trackBottom,
                GuildEngineTheme.PANEL
        );

        graphics.fill(
                trackLeft,
                TRACK_TOP,
                trackRight,
                TRACK_TOP + 1,
                GuildEngineTheme.BORDER
        );

        graphics.fill(
                trackLeft,
                trackBottom - 1,
                trackRight,
                trackBottom,
                GuildEngineTheme.BORDER
        );

        graphics.fill(
                trackLeft,
                TRACK_TOP,
                trackLeft + 1,
                trackBottom,
                GuildEngineTheme.BORDER
        );

        graphics.fill(
                trackRight - 1,
                TRACK_TOP,
                trackRight,
                trackBottom,
                GuildEngineTheme.BORDER
        );

        graphics.fill(
                trackLeft + 1,
                TRACK_TOP + 1,
                Math.max(trackLeft + 1, knobCenterX),
                trackBottom - 1,
                GuildEngineTheme.GOLD_DARK
        );

        int knobBackground = dragging
                ? GuildEngineTheme.GOLD
                : GuildEngineTheme.GOLD_DARK;

        int knobBorder = dragging
                ? GuildEngineTheme.BORDER_BRIGHT
                : GuildEngineTheme.GOLD;

        graphics.fill(
                knobLeft,
                knobTop,
                knobLeft + KNOB_WIDTH,
                knobTop + KNOB_HEIGHT,
                knobBackground
        );

        graphics.fill(
                knobLeft,
                knobTop,
                knobLeft + KNOB_WIDTH,
                knobTop + 1,
                knobBorder
        );

        graphics.fill(
                knobLeft,
                knobTop + KNOB_HEIGHT - 1,
                knobLeft + KNOB_WIDTH,
                knobTop + KNOB_HEIGHT,
                knobBorder
        );

        graphics.fill(
                knobLeft,
                knobTop,
                knobLeft + 1,
                knobTop + KNOB_HEIGHT,
                knobBorder
        );

        graphics.fill(
                knobLeft + KNOB_WIDTH - 1,
                knobTop,
                knobLeft + KNOB_WIDTH,
                knobTop + KNOB_HEIGHT,
                knobBorder
        );
    }

    private void onMouseDown(EasyEvent event) {
        if (!(event instanceof EasyMouseEvent mouseEvent)) {
            return;
        }

        if (!isPointBounded(mouseEvent.getMouseX(), mouseEvent.getMouseY())) {
            return;
        }

        if (targetsButton(mouseEvent.getTarget(), decreaseButton)
                || targetsButton(mouseEvent.getTarget(), increaseButton)) {
            return;
        }

        dragging = true;
        setValueFromMouse(mouseEvent.getMouseX(), mouseEvent.getMouseY());
    }

    private void onMouseDragged(EasyEvent event) {
        if (!dragging || !(event instanceof EasyMouseEvent mouseEvent)) {
            return;
        }

        setValueFromMouse(mouseEvent.getMouseX(), mouseEvent.getMouseY());
    }

    private void onMouseUp(EasyEvent event) {
        dragging = false;
    }

    private void setValueFromMouse(double mouseX, double mouseY) {
        float localMouseX = globalToLocalPoint(
                (float) mouseX,
                (float) mouseY
        ).x;

        int trackLeft = TRACK_LEFT;
        int trackRight = getWidth() - TRACK_RIGHT_PADDING;

        float ratio = (localMouseX - trackLeft) / (float) Math.max(1, trackRight - trackLeft);
        ratio = Math.max(0.0F, Math.min(1.0F, ratio));

        int rawValue = minimum + Math.round((maximum - minimum) * ratio);
        setValue(rawValue);
    }

    private int knobCenterX(int trackLeft, int trackRight) {
        float range = Math.max(1.0F, maximum - minimum);
        float ratio = (value - minimum) / range;
        return trackLeft + Math.round((trackRight - trackLeft) * ratio);
    }

    private int modifiedStep() {
        if (isKeyDown(InputConstants.KEY_LSHIFT)
                || isKeyDown(InputConstants.KEY_RSHIFT)) {
            return step * 10;
        }

        if (isKeyDown(InputConstants.KEY_LCONTROL)
                || isKeyDown(InputConstants.KEY_RCONTROL)) {
            return step * 5;
        }

        return step;
    }

    private boolean isKeyDown(int key) {
        return InputConstants.isKeyDown(
                Minecraft.getInstance().getWindow(),
                key
        );
    }

    private int snapAndClamp(int value) {
        int clamped = Math.max(minimum, Math.min(maximum, value));
        int stepsFromMinimum = Math.round((clamped - minimum) / (float) step);
        int snapped = minimum + stepsFromMinimum * step;

        return Math.max(minimum, Math.min(maximum, snapped));
    }

    private static boolean targetsButton(RenderableElement target, RenderableElement button) {
        RenderableElement current = target;

        while (current != null) {
            if (current == button) {
                return true;
            }

            current = current.getParent();
        }

        return false;
    }
}