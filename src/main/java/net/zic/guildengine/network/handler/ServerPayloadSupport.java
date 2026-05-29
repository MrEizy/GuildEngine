package net.zic.guildengine.network.handler;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.zic.guildengine.Config;

import java.util.UUID;

/**
 * Shared validation and translated-notice helpers for server payload handlers.
 */
final class ServerPayloadSupport {

    private ServerPayloadSupport() {
    }

    static Integer parseSlot(ServerPlayer player, String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            notice(player, Component.translatable("message.guildengine.treasury.invalid_slot"));
            return null;
        }
    }

    static UUID parseUuid(ServerPlayer player, String value) {
        UUID id = tryParseUuid(value);

        if (id == null) {
            notice(player, "message.guildengine.dashboard.invalid_target");
        }

        return id;
    }

    static UUID tryParseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    static void notice(ServerPlayer player, String translationKey, Object... arguments) {
        player.sendSystemMessage(Component.translatable(translationKey, arguments));
    }

    static void notice(ServerPlayer player, Component message) {
        player.sendSystemMessage(message);
    }

    static String singular() {
        return Config.ORGANIZATION_SINGULAR.get();
    }
}
