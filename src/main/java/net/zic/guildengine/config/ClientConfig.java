package net.zic.guildengine.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.zic.guildengine.client.ui.DashboardQuickAccessTarget;
import net.zic.guildengine.client.ui.DashboardThemePreset;
import net.zic.guildengine.client.ui.map.TerritoryMapQuality;

public final class ClientConfig {

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.DoubleValue DASHBOARD_SCALE;
    public static final ModConfigSpec.EnumValue<DashboardThemePreset> DASHBOARD_THEME;
    public static final ModConfigSpec.BooleanValue LARGE_TEXT;
    public static final ModConfigSpec.EnumValue<DashboardQuickAccessTarget> QUICK_ACCESS_PANEL;
    public static final ModConfigSpec.BooleanValue TERRITORY_INFLUENCE_BEACONS;
    public static final ModConfigSpec.EnumValue<TerritoryMapQuality> TERRITORY_MAP_QUALITY;
    public static final ModConfigSpec.IntValue TERRITORY_MAP_TILE_CACHE_ENTRIES;
    public static final ModConfigSpec.BooleanValue TERRITORY_MAP_SMOOTH_LOD;
    public static final ModConfigSpec.BooleanValue TERRITORY_MAP_PROFILE_RENDERING;
    public static final ModConfigSpec.IntValue TERRITORY_MAP_PROFILE_INTERVAL_SECONDS;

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

        TERRITORY_MAP_QUALITY = builder
                .comment("Maximum atlas zoom range and recommended rendering quality.")
                .translation("config.guildengine.client.territoryMapQuality")
                .defineEnum("territoryMapQuality", TerritoryMapQuality.DETAILED);

        TERRITORY_MAP_TILE_CACHE_ENTRIES = builder
                .comment("Maximum number of multi-resolution atlas tiles retained in client memory.")
                .translation("config.guildengine.client.territoryMapTileCacheEntries")
                .defineInRange("territoryMapTileCacheEntries", 896, 64, 2048);

        TERRITORY_MAP_SMOOTH_LOD = builder
                .comment("Blend between cached terrain detail levels while zooming.")
                .translation("config.guildengine.client.territoryMapSmoothLod")
                .define("territoryMapSmoothLod", true);

        TERRITORY_MAP_PROFILE_RENDERING = builder
                .comment("Periodically log Guild Atlas rendering timings.")
                .translation("config.guildengine.client.territoryMapProfileRendering")
                .define("territoryMapProfileRendering", false);

        TERRITORY_MAP_PROFILE_INTERVAL_SECONDS = builder
                .comment("Seconds between Guild Atlas rendering profile log entries.")
                .translation("config.guildengine.client.territoryMapProfileIntervalSeconds")
                .defineInRange("territoryMapProfileIntervalSeconds", 10, 2, 120);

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