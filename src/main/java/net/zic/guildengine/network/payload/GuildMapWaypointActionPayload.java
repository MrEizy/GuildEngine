package net.zic.guildengine.network.payload;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.zic.guildengine.GuildEngine;

public record GuildMapWaypointActionPayload(
        String action,
        String dimensionId,
        int x,
        int y,
        int z,
        String waypointId
) implements CustomPacketPayload {

    public static final String CREATE = "create";
    public static final String DELETE = "delete";
    public static final Type<GuildMapWaypointActionPayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(GuildEngine.MODID, "guild_map_waypoint_action")
    );
    public static final StreamCodec<ByteBuf, GuildMapWaypointActionPayload> STREAM_CODEC = StreamCodec.ofMember(
            GuildMapWaypointActionPayload::encode,
            GuildMapWaypointActionPayload::decode
    );

    public GuildMapWaypointActionPayload {
        action = action == null ? "" : action;
        dimensionId = dimensionId == null ? "" : dimensionId;
        waypointId = waypointId == null ? "" : waypointId;
    }

    public static GuildMapWaypointActionPayload create(String dimensionId, int x, int y, int z) {
        return new GuildMapWaypointActionPayload(CREATE, dimensionId, x, y, z, "");
    }

    public static GuildMapWaypointActionPayload delete(String waypointId) {
        return new GuildMapWaypointActionPayload(DELETE, "", 0, 0, 0, waypointId);
    }

    private void encode(ByteBuf buffer) {
        ByteBufCodecs.STRING_UTF8.encode(buffer, action);
        ByteBufCodecs.STRING_UTF8.encode(buffer, dimensionId);
        ByteBufCodecs.VAR_INT.encode(buffer, x);
        ByteBufCodecs.VAR_INT.encode(buffer, y);
        ByteBufCodecs.VAR_INT.encode(buffer, z);
        ByteBufCodecs.STRING_UTF8.encode(buffer, waypointId);
    }

    private static GuildMapWaypointActionPayload decode(ByteBuf buffer) {
        return new GuildMapWaypointActionPayload(
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer)
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
