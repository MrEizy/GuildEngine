package net.zic.guildengine.network.payload;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.zic.guildengine.GuildEngine;

public record GuildMapOverlayRequestPayload(
        String dimensionId,
        int centerChunkX,
        int centerChunkZ,
        int radius,
        long requestId
) implements CustomPacketPayload {

    public static final Type<GuildMapOverlayRequestPayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(GuildEngine.MODID, "guild_map_overlay_request")
    );
    public static final StreamCodec<ByteBuf, GuildMapOverlayRequestPayload> STREAM_CODEC =
            StreamCodec.ofMember(GuildMapOverlayRequestPayload::encode, GuildMapOverlayRequestPayload::decode);

    public GuildMapOverlayRequestPayload {
        dimensionId = dimensionId == null ? "" : dimensionId;
        requestId = Math.max(0L, requestId);
    }

    private void encode(ByteBuf buffer) {
        ByteBufCodecs.STRING_UTF8.encode(buffer, dimensionId);
        ByteBufCodecs.VAR_INT.encode(buffer, centerChunkX);
        ByteBufCodecs.VAR_INT.encode(buffer, centerChunkZ);
        ByteBufCodecs.VAR_INT.encode(buffer, radius);
        ByteBufCodecs.VAR_LONG.encode(buffer, requestId);
    }

    private static GuildMapOverlayRequestPayload decode(ByteBuf buffer) {
        return new GuildMapOverlayRequestPayload(
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_LONG.decode(buffer)
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
