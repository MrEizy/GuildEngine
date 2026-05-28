package net.zic.guildengine.client.ui.element;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;

import java.util.function.IntConsumer;

public final class UiStepSlider extends UiSurface {

    private final int minimum;
    private final int maximum;
    private final int step;
    private final IntConsumer changed;
    private int value;

    public UiStepSlider(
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
        this.minimum = minimum;
        this.maximum = maximum;
        this.step = step;
        this.changed = changed;
        this.value = clamp(value);

        addChild(new UiButton(frame, 2, 2, 18, 16, Component.translatable("gui.guildengine.control.decrease"), () -> setValue(this.value - this.step)));
        addChild(new UiButton(frame, width - 20, 2, 18, 16, Component.translatable("gui.guildengine.control.increase"), () -> setValue(this.value + this.step)));
    }

    public void setValue(int value) {
        int next = clamp(value);
        if (next == this.value) {
            return;
        }
        this.value = next;
        changed.accept(next);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        int trackLeft = 26;
        int trackRight = getWidth() - 26;
        int trackY = 9;
        graphics.fill(trackLeft, trackY, trackRight, trackY + 2, GuildEngineTheme.BORDER_BRIGHT);

        float ratio = (value - minimum) / (float) (maximum - minimum);
        int knobX = trackLeft + Math.round((trackRight - trackLeft - 4) * ratio);
        graphics.fill(trackLeft, trackY, knobX + 2, trackY + 2, GuildEngineTheme.GOLD_DARK);
        graphics.fill(knobX, trackY - 3, knobX + 4, trackY + 5, GuildEngineTheme.GOLD);
    }

    private int clamp(int value) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
