package net.zic.guildengine.network.payload;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.zic.guildengine.GuildEngine;

public record TerritoryMapRequestPayload(
        String dimensionId,
        int centerChunkX,
        int centerChunkZ,
        int radius,
        long requestId
) implements CustomPacketPayload {

    public static final Type<TerritoryMapRequestPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(
                    GuildEngine.MODID,
                    "territory_map_request"
            ));

    public static final StreamCodec<ByteBuf, TerritoryMapRequestPayload> STREAM_CODEC =
            StreamCodec.ofMember(TerritoryMapRequestPayload::encode, TerritoryMapRequestPayload::decode);

    public TerritoryMapRequestPayload {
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

    private static TerritoryMapRequestPayload decode(ByteBuf buffer) {
        return new TerritoryMapRequestPayload(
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
