package net.zic.guildengine.network.payload;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.zic.guildengine.GuildEngine;

import java.util.List;

public record GuildMapOverlayPayload(
        String dimensionId,
        int centerChunkX,
        int centerChunkZ,
        int radius,
        long requestId,
        String playerDimensionId,
        int playerBlockX,
        int playerBlockZ,
        int playerYaw,
        List<String> availableDimensions,
        List<ChunkOverlayView> chunks,
        List<StandardView> standards,
        List<OrganizationDashboardPayload.TerritoryMapWaypointView> waypoints,
        List<OrganizationDashboardPayload.TerritoryMapPoiView> pois
) implements CustomPacketPayload {

    public static final Type<GuildMapOverlayPayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(GuildEngine.MODID, "guild_map_overlay")
    );
    private static final StreamCodec<ByteBuf, List<String>> DIMENSION_LIST_CODEC =
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(64));
    private static final StreamCodec<ByteBuf, List<ChunkOverlayView>> CHUNK_LIST_CODEC =
            ChunkOverlayView.STREAM_CODEC.apply(ByteBufCodecs.list(12000));
    private static final StreamCodec<ByteBuf, List<StandardView>> STANDARD_LIST_CODEC =
            StandardView.STREAM_CODEC.apply(ByteBufCodecs.list(1024));
    private static final StreamCodec<ByteBuf, List<OrganizationDashboardPayload.TerritoryMapWaypointView>> WAYPOINT_LIST_CODEC =
            OrganizationDashboardPayload.TerritoryMapWaypointView.STREAM_CODEC.apply(ByteBufCodecs.list(128));
    private static final StreamCodec<ByteBuf, List<OrganizationDashboardPayload.TerritoryMapPoiView>> POI_LIST_CODEC =
            OrganizationDashboardPayload.TerritoryMapPoiView.STREAM_CODEC.apply(ByteBufCodecs.list(256));
    public static final StreamCodec<ByteBuf, GuildMapOverlayPayload> STREAM_CODEC =
            StreamCodec.ofMember(GuildMapOverlayPayload::encode, GuildMapOverlayPayload::decode);

    public GuildMapOverlayPayload {
        dimensionId = dimensionId == null ? "" : dimensionId;
        playerDimensionId = playerDimensionId == null ? "" : playerDimensionId;
        availableDimensions = availableDimensions == null ? List.of() : List.copyOf(availableDimensions);
        chunks = chunks == null ? List.of() : List.copyOf(chunks);
        standards = standards == null ? List.of() : List.copyOf(standards);
        waypoints = waypoints == null ? List.of() : List.copyOf(waypoints);
        pois = pois == null ? List.of() : List.copyOf(pois);
    }

    private void encode(ByteBuf buffer) {
        ByteBufCodecs.STRING_UTF8.encode(buffer, dimensionId);
        ByteBufCodecs.VAR_INT.encode(buffer, centerChunkX);
        ByteBufCodecs.VAR_INT.encode(buffer, centerChunkZ);
        ByteBufCodecs.VAR_INT.encode(buffer, radius);
        ByteBufCodecs.VAR_LONG.encode(buffer, requestId);
        ByteBufCodecs.STRING_UTF8.encode(buffer, playerDimensionId);
        ByteBufCodecs.VAR_INT.encode(buffer, playerBlockX);
        ByteBufCodecs.VAR_INT.encode(buffer, playerBlockZ);
        ByteBufCodecs.VAR_INT.encode(buffer, playerYaw);
        DIMENSION_LIST_CODEC.encode(buffer, availableDimensions);
        CHUNK_LIST_CODEC.encode(buffer, chunks);
        STANDARD_LIST_CODEC.encode(buffer, standards);
        WAYPOINT_LIST_CODEC.encode(buffer, waypoints);
        POI_LIST_CODEC.encode(buffer, pois);
    }

    private static GuildMapOverlayPayload decode(ByteBuf buffer) {
        return new GuildMapOverlayPayload(
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_LONG.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                DIMENSION_LIST_CODEC.decode(buffer),
                CHUNK_LIST_CODEC.decode(buffer),
                STANDARD_LIST_CODEC.decode(buffer),
                WAYPOINT_LIST_CODEC.decode(buffer),
                POI_LIST_CODEC.decode(buffer)
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record ChunkOverlayView(
            int chunkX,
            int chunkZ,
            String relationshipId,
            String organizationName,
            String anchorName,
            String anchorId,
            int tier,
            int influenceCount,
            boolean contested,
            int influenceStrength,
            OrganizationDashboardPayload.EmblemView emblem
    ) {
        public static final StreamCodec<ByteBuf, ChunkOverlayView> STREAM_CODEC =
                StreamCodec.ofMember(ChunkOverlayView::encode, ChunkOverlayView::decode);

        private void encode(ByteBuf buffer) {
            ByteBufCodecs.VAR_INT.encode(buffer, chunkX);
            ByteBufCodecs.VAR_INT.encode(buffer, chunkZ);
            ByteBufCodecs.STRING_UTF8.encode(buffer, relationshipId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, organizationName);
            ByteBufCodecs.STRING_UTF8.encode(buffer, anchorName);
            ByteBufCodecs.STRING_UTF8.encode(buffer, anchorId);
            ByteBufCodecs.VAR_INT.encode(buffer, tier);
            ByteBufCodecs.VAR_INT.encode(buffer, influenceCount);
            ByteBufCodecs.BOOL.encode(buffer, contested);
            ByteBufCodecs.VAR_INT.encode(buffer, influenceStrength);
            OrganizationDashboardPayload.EmblemView.STREAM_CODEC.encode(buffer, emblem);
        }

        private static ChunkOverlayView decode(ByteBuf buffer) {
            return new ChunkOverlayView(
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    OrganizationDashboardPayload.EmblemView.STREAM_CODEC.decode(buffer)
            );
        }
    }

    public record StandardView(
            String anchorId,
            String displayName,
            String organizationName,
            String relationshipId,
            int x,
            int y,
            int z,
            int tier,
            int radiusChunks,
            OrganizationDashboardPayload.EmblemView emblem
    ) {
        public static final StreamCodec<ByteBuf, StandardView> STREAM_CODEC =
                StreamCodec.ofMember(StandardView::encode, StandardView::decode);

        private void encode(ByteBuf buffer) {
            ByteBufCodecs.STRING_UTF8.encode(buffer, anchorId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, displayName);
            ByteBufCodecs.STRING_UTF8.encode(buffer, organizationName);
            ByteBufCodecs.STRING_UTF8.encode(buffer, relationshipId);
            ByteBufCodecs.VAR_INT.encode(buffer, x);
            ByteBufCodecs.VAR_INT.encode(buffer, y);
            ByteBufCodecs.VAR_INT.encode(buffer, z);
            ByteBufCodecs.VAR_INT.encode(buffer, tier);
            ByteBufCodecs.VAR_INT.encode(buffer, radiusChunks);
            OrganizationDashboardPayload.EmblemView.STREAM_CODEC.encode(buffer, emblem);
        }

        private static StandardView decode(ByteBuf buffer) {
            return new StandardView(
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    OrganizationDashboardPayload.EmblemView.STREAM_CODEC.decode(buffer)
            );
        }
    }
}
