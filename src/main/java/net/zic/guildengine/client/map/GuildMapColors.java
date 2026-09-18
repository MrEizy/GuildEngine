package net.zic.guildengine.client.map;

import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.network.payload.GuildMapOverlayPayload;

public final class GuildMapColors {

    private GuildMapColors() {
    }

    public static int territoryColor(GuildMapOverlayPayload.ChunkOverlayView view) {
        int emblem = opaque(view.emblem().toEmblem().backgroundColor().argb());
        return switch (view.relationshipId()) {
            case "ALLIED" -> blend(emblem, GuildEngineTheme.GOLD_MUTED, 0.30F);
            case "FOREIGN" -> blend(emblem, GuildEngineTheme.DANGER, 0.22F);
            default -> emblem;
        };
    }

    public static int relationColor(String relationshipId) {
        return switch (relationshipId) {
            case "MEMBER" -> GuildEngineTheme.JADE;
            case "ALLIED" -> GuildEngineTheme.GOLD_MUTED;
            case "FOREIGN" -> GuildEngineTheme.DANGER;
            default -> GuildEngineTheme.TEXT_MUTED;
        };
    }

    public static int withAlpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0x00FFFFFF);
    }

    public static int opaque(int color) {
        return 0xFF000000 | (color & 0x00FFFFFF);
    }

    public static int shade(int color, int amount) {
        int red = Math.max(0, Math.min(255, ((color >> 16) & 0xFF) + amount));
        int green = Math.max(0, Math.min(255, ((color >> 8) & 0xFF) + amount));
        int blue = Math.max(0, Math.min(255, (color & 0xFF) + amount));
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }

    public static int blend(int bottom, int top, float amount) {
        float accepted = Math.max(0.0F, Math.min(1.0F, amount));
        int red = Math.round(((bottom >> 16) & 0xFF) + (((top >> 16) & 0xFF) - ((bottom >> 16) & 0xFF)) * accepted);
        int green = Math.round(((bottom >> 8) & 0xFF) + (((top >> 8) & 0xFF) - ((bottom >> 8) & 0xFF)) * accepted);
        int blue = Math.round((bottom & 0xFF) + ((top & 0xFF) - (bottom & 0xFF)) * accepted);
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }
}
