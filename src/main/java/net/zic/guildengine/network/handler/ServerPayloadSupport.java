package net.zic.guildengine.network.handler;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.zic.guildengine.config.Config;

import java.util.UUID;

public final class ServerPayloadSupport {

    private ServerPayloadSupport() {
    }

    public static Integer parseSlot(ServerPlayer player, String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            notice(player, Component.translatable("message.guildengine.treasury.invalid_slot"));
            return null;
        }
    }

    public static Integer parseAmount(ServerPlayer player, String value) {
        try {
            int amount = Integer.parseInt(value);
            if (amount <= 0) {
                throw new NumberFormatException();
            }
            return amount;
        } catch (NumberFormatException exception) {
            notice(player, Component.translatable("message.guildengine.treasury.invalid_amount"));
            return null;
        }
    }

    public static UUID parseUuid(ServerPlayer player, String value) {
        UUID id = tryParseUuid(value);

        if (id == null) {
            notice(player, "message.guildengine.dashboard.invalid_target");
        }

        return id;
    }

    public static UUID tryParseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    public static GuildCommandResult success(String translationKey, Object... arguments) {
        return GuildCommandResult.success(translationKey, arguments);
    }

    public static GuildCommandResult failure(String translationKey, Object... arguments) {
        return GuildCommandResult.failure(translationKey, arguments);
    }

    public static void notice(ServerPlayer player, String translationKey, Object... arguments) {
        GuildCommandResult.info(Component.translatable(translationKey, arguments)).sendTo(player);
    }

    public static void notice(ServerPlayer player, Component message) {
        GuildCommandResult.info(message).sendTo(player);
    }

    public static String singular() {
        return Config.ORGANIZATION_SINGULAR.get();
    }
}
