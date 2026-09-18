package net.zic.guildengine.network.payload;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.zic.guildengine.GuildEngine;

public record GuildMapWorldIdentityPayload(String worldId) implements CustomPacketPayload {

    public static final Type<GuildMapWorldIdentityPayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(GuildEngine.MODID, "guild_map_world_identity")
    );
    public static final StreamCodec<ByteBuf, GuildMapWorldIdentityPayload> STREAM_CODEC =
            StreamCodec.ofMember(GuildMapWorldIdentityPayload::encode, GuildMapWorldIdentityPayload::decode);

    public GuildMapWorldIdentityPayload {
        worldId = worldId == null ? "" : worldId;
    }

    private void encode(ByteBuf buffer) {
        ByteBufCodecs.STRING_UTF8.encode(buffer, worldId);
    }

    private static GuildMapWorldIdentityPayload decode(ByteBuf buffer) {
        return new GuildMapWorldIdentityPayload(ByteBufCodecs.STRING_UTF8.decode(buffer));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
