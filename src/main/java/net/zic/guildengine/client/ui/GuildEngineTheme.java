package net.zic.guildengine.client.ui;

import net.zic.guildengine.config.ClientConfig;


public final class GuildEngineTheme {

    public static final int DASHBOARD_WIDTH = 650;
    public static final int DASHBOARD_HEIGHT = 350;

    public static final int JADE = 0xFF45B293;
    public static final int JADE_DARK = 0xFF234A40;
    public static final int DANGER = 0xFFD9584F;
    public static final int DANGER_DARK = 0xFF492721;

    public static int VEIL;
    public static int ROOT;
    public static int NAVIGATION;
    public static int PANEL;
    public static int PANEL_RAISED;
    public static int PANEL_DISABLED;
    public static int BORDER;
    public static int TEXT_PRIMARY;
    public static int TEXT_MUTED;
    public static int TEXT_DARK;

    public static int PANEL_HOVERED;
    public static int BORDER_BRIGHT;
    public static int GOLD;
    public static int GOLD_MUTED;
    public static int GOLD_DARK;
    public static int NAV_SELECTED;

    static {
        applyPreset(DashboardThemePreset.GOLD);
    }

    public static void applyClientPreferences() {
        applyPreset(ClientConfig.DASHBOARD_THEME.get());
    }

    public static DashboardThemePreset currentPreset() {
        return ClientConfig.DASHBOARD_THEME.get();
    }

    private static void applyPreset(DashboardThemePreset preset) {
        VEIL = preset.veil();
        ROOT = preset.root();
        NAVIGATION = preset.navigation();
        PANEL = preset.panel();
        PANEL_RAISED = preset.panelRaised();
        PANEL_DISABLED = preset.panelDisabled();
        BORDER = preset.border();
        TEXT_PRIMARY = preset.textPrimary();
        TEXT_MUTED = preset.textMuted();
        TEXT_DARK = preset.textDark();

        GOLD = preset.accent();
        GOLD_MUTED = preset.accentMuted();
        GOLD_DARK = preset.accentDark();
        BORDER_BRIGHT = preset.borderBright();
        PANEL_HOVERED = preset.panelHovered();
        NAV_SELECTED = preset.selectedBackground();
    }

    private GuildEngineTheme() {
    }
}
