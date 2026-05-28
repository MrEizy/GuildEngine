package net.zic.guildengine.client.ui.element;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.zic.guildengine.client.ui.GuildEngineTheme;

public class UiButton extends HoverAwareButton {

    private final Component label;
    private final Runnable action;

    private boolean disabled;
    private boolean danger;

    public UiButton(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            String label,
            Runnable action
    ) {
        this(frame, x, y, width, height, Component.literal(label), action);
    }

    public UiButton(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            Component label,
            Runnable action
    ) {
        super(frame, x, y);

        this.label = label;
        this.action = action;

        setWidth(width);
        setHeight(height);
    }

    @Override
    public void onClick() {
        if (!disabled && action != null) {
            action.run();
        }
    }

    @Override
    public void render(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        int background = getBackgroundColor();
        int border = getBorderColor();
        int text = getTextColor();

        graphics.fill(0, 0, getWidth(), getHeight(), background);
        drawBorder(graphics, border);
        drawCenteredText(graphics, label, text);
    }

    protected int getBackgroundColor() {
        if (disabled) {
            return GuildEngineTheme.PANEL_DISABLED;
        }

        if (danger) {
            return isHovered()
                    ? 0xFF62302A
                    : GuildEngineTheme.DANGER_DARK;
        }

        return isHovered()
                ? GuildEngineTheme.PANEL_HOVERED
                : GuildEngineTheme.PANEL_RAISED;
    }

    protected int getBorderColor() {
        if (disabled) {
            return GuildEngineTheme.PANEL_DISABLED;
        }

        if (danger) {
            return GuildEngineTheme.DANGER;
        }

        return isHovered()
                ? GuildEngineTheme.BORDER_BRIGHT
                : GuildEngineTheme.BORDER;
    }

    protected int getTextColor() {
        if (disabled) {
            return GuildEngineTheme.TEXT_DARK;
        }

        if (danger) {
            return GuildEngineTheme.DANGER;
        }

        return GuildEngineTheme.TEXT_PRIMARY;
    }

    protected void drawBorder(GuiGraphicsExtractor graphics, int color) {
        graphics.fill(0, 0, getWidth(), 1, color);
        graphics.fill(0, getHeight() - 1, getWidth(), getHeight(), color);
        graphics.fill(0, 0, 1, getHeight(), color);
        graphics.fill(getWidth() - 1, 0, getWidth(), getHeight(), color);
    }

    protected void drawCenteredText(
            GuiGraphicsExtractor graphics,
            Component value,
            int color
    ) {
        FormattedCharSequence sequence = value.getVisualOrderText();

        int width = Minecraft.getInstance().font.width(sequence);
        int x = Math.max(3, (getWidth() - width) / 2);
        int y = Math.max(
                3,
                (getHeight() - Minecraft.getInstance().font.lineHeight) / 2
        );

        graphics.text(
                Minecraft.getInstance().font,
                sequence,
                x,
                y,
                color,
                true
        );
    }

    public void setDisabled(boolean disabled) {
        this.disabled = disabled;
    }

    public void setDanger(boolean danger) {
        this.danger = danger;
    }

    public boolean isDisabled() {
        return disabled;
    }
}
