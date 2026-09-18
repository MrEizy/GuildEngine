package net.zic.guildengine.features.territory.map;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.zic.guildengine.features.territory.TerritoryManager;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class TerritoryMapWaypointManager {

    public static final int MAX_WAYPOINTS_PER_PLAYER = 64;
    public static final int DEFAULT_WAYPOINT_COLOR = 0xFF52C7A5;

    private final TerritoryMapWaypointSavedData data;

    private TerritoryMapWaypointManager(MinecraftServer server) {
        this.data = TerritoryMapWaypointSavedData.get(server);
    }

    public static TerritoryMapWaypointManager get(MinecraftServer server) {
        return new TerritoryMapWaypointManager(server);
    }

    public List<TerritoryMapWaypoint> waypointsFor(ServerPlayer player) {
        return data.waypoints().stream()
                .filter(waypoint -> waypoint.ownerId().equals(player.getUUID()))
                .sorted(Comparator.comparingLong(TerritoryMapWaypoint::createdAt))
                .toList();
    }

    public List<TerritoryMapWaypoint> waypointsForMap(
            ServerPlayer player,
            String dimensionId,
            int centerChunkX,
            int centerChunkZ,
            int radius
    ) {
        int minimumChunkX = centerChunkX - radius;
        int maximumChunkX = centerChunkX + radius;
        int minimumChunkZ = centerChunkZ - radius;
        int maximumChunkZ = centerChunkZ + radius;

        return waypointsFor(player).stream()
                .filter(waypoint -> dimensionId.equals(waypoint.dimensionId()))
                .filter(waypoint -> waypoint.chunkX() >= minimumChunkX && waypoint.chunkX() <= maximumChunkX)
                .filter(waypoint -> waypoint.chunkZ() >= minimumChunkZ && waypoint.chunkZ() <= maximumChunkZ)
                .toList();
    }

    public CreateStatus create(ServerPlayer player, BlockPos requestedPosition) {
        return create(player, (ServerLevel) player.level(), requestedPosition);
    }

    public CreateStatus create(ServerPlayer player, ServerLevel level, BlockPos requestedPosition) {
        List<TerritoryMapWaypoint> existing = waypointsFor(player);
        if (existing.size() >= MAX_WAYPOINTS_PER_PLAYER) {
            return CreateStatus.LIMIT_REACHED;
        }

        String dimensionId = TerritoryManager.dimensionId(level);
        int requestedChunkX = requestedPosition.getX() >> 4;
        int requestedChunkZ = requestedPosition.getZ() >> 4;
        if (existing.stream().anyMatch(waypoint -> dimensionId.equals(waypoint.dimensionId())
                && waypoint.chunkX() == requestedChunkX
                && waypoint.chunkZ() == requestedChunkZ)) {
            return CreateStatus.ALREADY_EXISTS;
        }

        int minimumY = level.getMinY();
        int maximumY = level.getMaxY() - 1;
        BlockPos position = new BlockPos(
                requestedPosition.getX(),
                Math.max(minimumY, Math.min(maximumY, requestedPosition.getY())),
                requestedPosition.getZ()
        );
        String displayName = "Waypoint " + (existing.size() + 1);
        TerritoryMapWaypoint waypoint = TerritoryMapWaypoint.create(
                player.getUUID(),
                dimensionId,
                position,
                displayName,
                DEFAULT_WAYPOINT_COLOR
        );
        data.put(waypoint);
        return CreateStatus.SUCCESS;
    }

    public RemoveStatus remove(ServerPlayer player, UUID waypointId) {
        Optional<TerritoryMapWaypoint> waypoint = data.find(waypointId);
        if (waypoint.isEmpty()) {
            return RemoveStatus.NOT_FOUND;
        }
        if (!waypoint.get().ownerId().equals(player.getUUID())) {
            return RemoveStatus.NOT_OWNED;
        }
        data.remove(waypointId);
        return RemoveStatus.SUCCESS;
    }

    public enum CreateStatus {
        SUCCESS,
        LIMIT_REACHED,
        ALREADY_EXISTS
    }

    public enum RemoveStatus {
        SUCCESS,
        NOT_FOUND,
        NOT_OWNED
    }
}
