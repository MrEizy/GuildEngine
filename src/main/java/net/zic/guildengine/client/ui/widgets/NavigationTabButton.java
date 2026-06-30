package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.DashboardTab;
import net.zic.guildengine.client.ui.GuildEngineTheme;

import java.util.function.Consumer;

public final class NavigationTabButton extends GEButton {

    private final DashboardTab tab;
    private boolean selected;

    public NavigationTabButton(
            UIFrame frame,
            int x,
            int y,
            int width,
            String label,
            DashboardTab tab,
            Consumer<DashboardTab> action
    ) {
        this(frame, x, y, width, Component.literal(label), tab, action);
    }

    public NavigationTabButton(
            UIFrame frame,
            int x,
            int y,
            int width,
            Component label,
            DashboardTab tab,
            Consumer<DashboardTab> action
    ) {
        super(
                frame,
                x,
                y,
                width,
                31,
                label,
                tab == null ? null : () -> action.accept(tab)
        );

        this.tab = tab;
    }

    @Override
    public void render(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        super.render(graphics, mouseX, mouseY, partialTick);

        if (selected) {
            graphics.fill(
                    2,
                    getHeight() - 3,
                    getWidth() - 2,
                    getHeight(),
                    GuildEngineTheme.GOLD
            );
        }
    }

    @Override
    protected int getBackgroundColor() {
        if (isDisabled()) {
            return GuildEngineTheme.PANEL_DISABLED;
        }

        if (selected) {
            return GuildEngineTheme.NAV_SELECTED;
        }

        return isHovered()
                ? GuildEngineTheme.PANEL_HOVERED
                : GuildEngineTheme.NAVIGATION;
    }

    @Override
    protected int getBorderColor() {
        if (selected) {
            return GuildEngineTheme.GOLD_DARK;
        }

        return GuildEngineTheme.NAVIGATION;
    }

    @Override
    protected int getTextColor() {
        if (selected) {
            return GuildEngineTheme.GOLD;
        }

        return super.getTextColor();
    }

    public DashboardTab getTab() {
        return tab;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }
}
