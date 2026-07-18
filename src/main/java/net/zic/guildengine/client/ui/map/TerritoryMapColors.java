package net.zic.guildengine.client.ui.map;

import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class TerritoryMapColors {

    private TerritoryMapColors() {
    }

    public static int relationColor(String relationshipId) {
        return switch (relationshipId) {
            case "MEMBER" -> GuildEngineTheme.JADE;
            case "ALLIED" -> GuildEngineTheme.GOLD_MUTED;
            case "FOREIGN" -> GuildEngineTheme.DANGER;
            default -> GuildEngineTheme.TEXT_MUTED;
        };
    }

    public static int territoryColor(OrganizationDashboardPayload.TerritoryMapChunkView view) {
        int emblem = opaque(view.emblem().toEmblem().backgroundColor().argb());
        return switch (view.relationshipId()) {
            case "ALLIED" -> blend(emblem, GuildEngineTheme.GOLD_MUTED, 0.32F);
            case "FOREIGN" -> blend(emblem, GuildEngineTheme.DANGER, 0.25F);
            default -> emblem;
        };
    }

    public static int withAlpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0x00FFFFFF);
    }

    public static int blend(int bottom, int top, float amount) {
        float acceptedAmount = Math.max(0.0F, Math.min(1.0F, amount));
        int red = blendChannel((bottom >> 16) & 0xFF, (top >> 16) & 0xFF, acceptedAmount);
        int green = blendChannel((bottom >> 8) & 0xFF, (top >> 8) & 0xFF, acceptedAmount);
        int blue = blendChannel(bottom & 0xFF, top & 0xFF, acceptedAmount);
        return 0xFF000000 | (red << 16) | (green << 8) | blue;
    }

    public static int darken(int color, int amount) {
        int red = Math.max(0, ((color >> 16) & 0xFF) - amount);
        int green = Math.max(0, ((color >> 8) & 0xFF) - amount);
        int blue = Math.max(0, (color & 0xFF) - amount);
        return 0xFF000000 | (red << 16) | (green << 8) | blue;
    }

    public static int opaque(int color) {
        return 0xFF000000 | (color & 0x00FFFFFF);
    }

    private static int blendChannel(int bottom, int top, float amount) {
        return Math.round(bottom + (top - bottom) * amount);
    }
}
