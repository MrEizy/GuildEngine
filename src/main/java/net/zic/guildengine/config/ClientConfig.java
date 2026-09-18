package net.zic.guildengine.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.zic.guildengine.client.ui.DashboardQuickAccessTarget;
import net.zic.guildengine.client.ui.DashboardThemePreset;

public final class ClientConfig {

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.DoubleValue DASHBOARD_SCALE;
    public static final ModConfigSpec.EnumValue<DashboardThemePreset> DASHBOARD_THEME;
    public static final ModConfigSpec.BooleanValue LARGE_TEXT;
    public static final ModConfigSpec.EnumValue<DashboardQuickAccessTarget> QUICK_ACCESS_PANEL;
    public static final ModConfigSpec.BooleanValue TERRITORY_INFLUENCE_BEACONS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("interface");

        DASHBOARD_SCALE = builder
                .comment(
                        "Guild Engine dashboard size before gentle Minecraft GUI-scale adjustment.",
                        "Use 1.25 for compact layouts and up to 2.35 for larger displays."
                )
                .translation("config.guildengine.client.dashboardScale")
                .defineInRange("dashboardScale", 1.72D, 1.25D, 2.35D);

        DASHBOARD_THEME = builder
                .comment("Local dashboard accent theme. Does not change organization emblems.")
                .translation("config.guildengine.client.dashboardTheme")
                .defineEnum("dashboardTheme", DashboardThemePreset.GOLD);

        LARGE_TEXT = builder
                .comment("Slightly enlarge text used in Guild Engine screens.")
                .translation("config.guildengine.client.largeText")
                .define("largeText", false);

        QUICK_ACCESS_PANEL = builder
                .comment(
                        "Panel opened by Guild Engine's quick-access key binding.",
                        "Unavailable or disabled panels safely open the dashboard instead."
                )
                .translation("config.guildengine.client.quickAccessPanel")
                .defineEnum("quickAccessPanel", DashboardQuickAccessTarget.DASHBOARD);

        builder.pop();

        builder.push("territory");

        TERRITORY_INFLUENCE_BEACONS = builder
                .comment(
                        "Render translucent vertical influence curtains around loaded organization standards.",
                        "The curtain uses the standard's emblem colour and fades as it rises."
                )
                .translation("config.guildengine.client.territoryInfluenceBeacons")
                .define("territoryInfluenceBeacons", true);


        builder.pop();

        SPEC = builder.build();
    }

    public static float textScaleMultiplier() {
        return LARGE_TEXT.get() ? 1.18F : 1.0F;
    }


    public static void savePreferences() {
        SPEC.save();
    }

    private ClientConfig() {
    }
}