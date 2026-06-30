package net.zic.guildengine.network.handler;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public record GuildCommandResult(boolean success, Component message) {

    public static GuildCommandResult success(String translationKey, Object... arguments) {
        return new GuildCommandResult(true, Component.translatable(translationKey, arguments));
    }

    public static GuildCommandResult failure(String translationKey, Object... arguments) {
        return new GuildCommandResult(false, Component.translatable(translationKey, arguments));
    }

    public static GuildCommandResult info(Component message) {
        return new GuildCommandResult(true, message);
    }

    public void sendTo(ServerPlayer player) {
        player.sendSystemMessage(message);
    }
}
