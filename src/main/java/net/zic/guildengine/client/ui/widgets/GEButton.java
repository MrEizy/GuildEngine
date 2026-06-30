package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.core.GuildRenderer;

public class GEButton extends HoverAwareButton {

    private final Component label;
    private final Runnable action;

    private boolean disabled;
    private boolean danger;
    private boolean selected;

    public GEButton(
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

    public GEButton(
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

        if (selected) {
            return GuildEngineTheme.PANEL_HOVERED;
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

        if (selected) {
            return GuildEngineTheme.GOLD_DARK;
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

        if (selected) {
            return GuildEngineTheme.GOLD;
        }

        return GuildEngineTheme.TEXT_PRIMARY;
    }

    protected void drawBorder(GuiGraphicsExtractor graphics, int color) {
        GuildRenderer.drawBorder(graphics, getWidth(), getHeight(), color);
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

    public void setDisabled(boolean disabled) {
        this.disabled = disabled;
    }

    public void setDanger(boolean danger) {
        this.danger = danger;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public boolean isSelected() {
        return selected;
    }

    public boolean isDisabled() {
        return disabled;
    }
}
