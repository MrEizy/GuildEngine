package net.zic.guildengine.network.payload;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.zic.guildengine.GuildEngine;


public record TerritoryMapRequestPayload(
        int centerChunkX,
        int centerChunkZ,
        int radius
) implements CustomPacketPayload {

    public static final Type<TerritoryMapRequestPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(
                    GuildEngine.MODID,
                    "territory_map_request"
            ));

    public static final StreamCodec<ByteBuf, TerritoryMapRequestPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    TerritoryMapRequestPayload::centerChunkX,
                    ByteBufCodecs.VAR_INT,
                    TerritoryMapRequestPayload::centerChunkZ,
                    ByteBufCodecs.VAR_INT,
                    TerritoryMapRequestPayload::radius,
                    TerritoryMapRequestPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
