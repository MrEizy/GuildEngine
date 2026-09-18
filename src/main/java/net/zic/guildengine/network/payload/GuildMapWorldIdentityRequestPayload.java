package net.zic.guildengine.network.payload;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.zic.guildengine.GuildEngine;

public record GuildMapWorldIdentityRequestPayload(int protocolMarker) implements CustomPacketPayload {

    public static final GuildMapWorldIdentityRequestPayload INSTANCE = new GuildMapWorldIdentityRequestPayload(1);
    public static final Type<GuildMapWorldIdentityRequestPayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(GuildEngine.MODID, "guild_map_world_identity_request")
    );
    public static final StreamCodec<ByteBuf, GuildMapWorldIdentityRequestPayload> STREAM_CODEC =
            StreamCodec.ofMember(GuildMapWorldIdentityRequestPayload::encode, GuildMapWorldIdentityRequestPayload::decode);

    private void encode(ByteBuf buffer) {
        ByteBufCodecs.VAR_INT.encode(buffer, protocolMarker);
    }

    private static GuildMapWorldIdentityRequestPayload decode(ByteBuf buffer) {
        return new GuildMapWorldIdentityRequestPayload(ByteBufCodecs.VAR_INT.decode(buffer));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
