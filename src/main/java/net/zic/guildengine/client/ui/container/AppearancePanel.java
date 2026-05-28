package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.ClientConfig;
import net.zic.guildengine.client.ui.DashboardQuickAccessTarget;
import net.zic.guildengine.client.ui.DashboardThemePreset;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.network.payload.RequestOrganizationDashboardPayload;

public final class AppearancePanel extends UiSurface {

    public AppearancePanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            Runnable backAction
    ) {
        super(
                frame,
                8,
                84,
                GuildEngineTheme.DASHBOARD_WIDTH - 16,
                258,
                GuildEngineTheme.PANEL,
                GuildEngineTheme.BORDER
        );

        addChild(new UiText(
                frame, 18, 16, 330, 18,
                Component.translatable("gui.guildengine.appearance.title"),
                GuildEngineTheme.GOLD, 1.4f
        ));

        addChild(new UiText(
                frame, 18, 40, 560, 12,
                Component.translatable("gui.guildengine.appearance.description"),
                GuildEngineTheme.TEXT_MUTED, 0.84f
        ));

        addChild(new UiButton(
                frame, 521, 15, 94, 24,
                Component.translatable("gui.guildengine.back"),
                backAction
        ));

        UiSurface visual = new UiSurface(
                frame, 18, 60, 598, 190,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER
        );

        visual.addChild(new UiText(
                frame, 14, 12, 250, 12,
                Component.translatable("gui.guildengine.appearance.local_only"),
                GuildEngineTheme.GOLD_MUTED, 0.78f
        ));

        DashboardThemePreset selectedTheme = GuildEngineTheme.currentPreset();

        addThemeRow(frame, visual, selectedTheme);
        addScaleRow(frame, visual);
        addTextRow(frame, visual);
        addQuickAccessRow(frame, visual);

        addChild(visual);
    }

    private void addThemeRow(
            UIFrame frame,
            UiSurface parent,
            DashboardThemePreset selectedTheme
    ) {
        parent.addChild(new UiText(
                frame, 16, 39, 170, 12,
                Component.translatable("gui.guildengine.appearance.theme"),
                GuildEngineTheme.TEXT_PRIMARY, 0.93f
        ));

        parent.addChild(new UiText(
                frame, 16, 55, 210, 10,
                Component.translatable("gui.guildengine.appearance.theme.description"),
                GuildEngineTheme.TEXT_MUTED, 0.72f
        ));

        parent.addChild(new UiButton(
                frame, 294, 42, 28, 23, Component.translatable("gui.guildengine.control.left"),
                () -> changeTheme(selectedTheme.previous())
        ));

        parent.addChild(new UiText(
                frame, 327, 49, 106, 12,
                Component.translatable("gui.guildengine.theme." + selectedTheme.id()),
                GuildEngineTheme.GOLD, 0.92f
        ).centered());

        parent.addChild(new UiButton(
                frame, 438, 42, 28, 23, Component.translatable("gui.guildengine.control.right"),
                () -> changeTheme(selectedTheme.next())
        ));

        parent.addChild(new PalettePreview(frame, 480, 42, 101, 23, selectedTheme));
    }

    private void addScaleRow(UIFrame frame, UiSurface parent) {
        double scale = ClientConfig.DASHBOARD_SCALE.get();

        parent.addChild(new UiText(
                frame, 16, 79, 170, 12,
                Component.translatable("gui.guildengine.appearance.scale"),
                GuildEngineTheme.TEXT_PRIMARY, 0.93f
        ));

        parent.addChild(new UiText(
                frame, 16, 95, 245, 10,
                Component.translatable("gui.guildengine.appearance.scale.description"),
                GuildEngineTheme.TEXT_MUTED, 0.72f
        ));

        UiButton decrease = new UiButton(
                frame, 326, 82, 28, 23, Component.translatable("gui.guildengine.control.decrease"),
                () -> changeScale(scale - 0.10D)
        );
        decrease.setDisabled(scale <= 1.25D);
        parent.addChild(decrease);

        parent.addChild(new UiText(
                frame, 360, 89, 115, 12,
                String.format("%.2fx", scale),
                GuildEngineTheme.GOLD, 0.92f
        ).centered());

        UiButton increase = new UiButton(
                frame, 481, 82, 28, 23, Component.translatable("gui.guildengine.control.increase"),
                () -> changeScale(scale + 0.10D)
        );
        increase.setDisabled(scale >= 2.35D);
        parent.addChild(increase);
    }

    private void addTextRow(UIFrame frame, UiSurface parent) {
        boolean enlarged = ClientConfig.LARGE_TEXT.get();

        parent.addChild(new UiText(
                frame, 16, 119, 170, 12,
                Component.translatable("gui.guildengine.appearance.large_text"),
                GuildEngineTheme.TEXT_PRIMARY, 0.93f
        ));

        parent.addChild(new UiText(
                frame, 16, 135, 245, 10,
                Component.translatable("gui.guildengine.appearance.large_text.description"),
                GuildEngineTheme.TEXT_MUTED, 0.72f
        ));

        parent.addChild(new UiButton(
                frame, 326, 122, 183, 23,
                Component.translatable(enlarged
                        ? "gui.guildengine.state.enabled"
                        : "gui.guildengine.state.disabled"),
                () -> {
                    ClientConfig.LARGE_TEXT.set(!enlarged);
                    ClientConfig.savePreferences();
                    refreshDashboard();
                }
        ));
    }


    private void addQuickAccessRow(UIFrame frame, UiSurface parent) {
        DashboardQuickAccessTarget target = ClientConfig.QUICK_ACCESS_PANEL.get();

        parent.addChild(new UiText(
                frame, 16, 154, 210, 12,
                Component.translatable("gui.guildengine.appearance.quick_access"),
                GuildEngineTheme.TEXT_PRIMARY, 0.93f
        ));

        parent.addChild(new UiText(
                frame, 16, 170, 260, 10,
                Component.translatable("gui.guildengine.appearance.quick_access.description"),
                GuildEngineTheme.TEXT_MUTED, 0.72f
        ));

        parent.addChild(new UiButton(
                frame, 294, 157, 28, 23, Component.translatable("gui.guildengine.control.left"),
                () -> changeQuickAccessTarget(target.previous())
        ));

        parent.addChild(new UiText(
                frame, 327, 164, 182, 12,
                Component.translatable(target.translationKey()),
                GuildEngineTheme.GOLD, 0.92f
        ).centered());

        parent.addChild(new UiButton(
                frame, 514, 157, 28, 23, Component.translatable("gui.guildengine.control.right"),
                () -> changeQuickAccessTarget(target.next())
        ));
    }

    private static void changeQuickAccessTarget(DashboardQuickAccessTarget target) {
        ClientConfig.QUICK_ACCESS_PANEL.set(target);
        ClientConfig.savePreferences();
        refreshDashboard();
    }

    private static void changeTheme(DashboardThemePreset preset) {
        ClientConfig.DASHBOARD_THEME.set(preset);
        ClientConfig.savePreferences();
        GuildEngineTheme.applyClientPreferences();
        refreshDashboard();
    }

    private static void changeScale(double requestedScale) {
        double clamped = Math.max(1.25D, Math.min(2.35D, requestedScale));
        ClientConfig.DASHBOARD_SCALE.set(Math.round(clamped * 100.0D) / 100.0D);
        ClientConfig.savePreferences();
        refreshDashboard();
    }

    private static void refreshDashboard() {
        ClientPacketDistributor.sendToServer(RequestOrganizationDashboardPayload.INSTANCE);
    }

    private static final class PalettePreview extends RenderableElement {

        private final DashboardThemePreset theme;

        private PalettePreview(
                UIFrame frame,
                int x,
                int y,
                int width,
                int height,
                DashboardThemePreset theme
        ) {
            super(frame, x, y);
            this.theme = theme;
            setWidth(width);
            setHeight(height);
        }

        @Override
        public void render(
                GuiGraphicsExtractor graphics,
                int mouseX,
                int mouseY,
                float partialTick
        ) {
            graphics.fill(0, 0, getWidth(), getHeight(), theme.panel());
            graphics.fill(1, 1, getWidth() - 1, getHeight() - 1, theme.panelRaised());
            graphics.fill(5, 5, 25, getHeight() - 5, theme.accent());
            graphics.fill(29, 5, 49, getHeight() - 5, theme.accentMuted());
            graphics.fill(53, 5, 73, getHeight() - 5, theme.borderBright());
            graphics.fill(77, 5, getWidth() - 5, getHeight() - 5, theme.selectedBackground());
            graphics.fill(0, 0, getWidth(), 1, theme.border());
            graphics.fill(0, getHeight() - 1, getWidth(), getHeight(), theme.border());
            graphics.fill(0, 0, 1, getHeight(), theme.border());
            graphics.fill(getWidth() - 1, 0, getWidth(), getHeight(), theme.border());
        }
    }
}
