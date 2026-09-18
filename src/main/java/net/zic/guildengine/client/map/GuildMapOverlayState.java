package net.zic.guildengine.client.map;

import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.network.payload.GuildMapOverlayPayload;
import net.zic.guildengine.network.payload.GuildMapOverlayRequestPayload;

import java.util.HashMap;
import java.util.Map;

public final class GuildMapOverlayState {

    private static final long MIN_REQUEST_INTERVAL_NANOS = 750_000_000L;
    private static final long PERIODIC_REFRESH_NANOS = 10_000_000_000L;
    private static final long MEMBER_REFRESH_NANOS = 2_000_000_000L;
    private static GuildMapOverlayPayload payload;
    private static Map<Long, GuildMapOverlayPayload.ChunkOverlayView> chunkIndex = Map.of();
    private static long nextRequestId = 1L;
    private static long lastRequestNanos;
    private static int requestedCenterChunkX = Integer.MIN_VALUE;
    private static int requestedCenterChunkZ = Integer.MIN_VALUE;
    private static int requestedRadius;
    private static String requestedDimension = "";
    private static boolean invalidated;

    private GuildMapOverlayState() {
    }

    public static synchronized void apply(GuildMapOverlayPayload incoming) {
        if (payload != null && incoming.requestId() < payload.requestId()) {
            return;
        }
        payload = incoming;
        Map<Long, GuildMapOverlayPayload.ChunkOverlayView> index = new HashMap<>();
        for (GuildMapOverlayPayload.ChunkOverlayView chunk : incoming.chunks()) {
            index.put(chunkKey(chunk.chunkX(), chunk.chunkZ()), chunk);
        }
        chunkIndex = Map.copyOf(index);
        invalidated = false;
    }

    public static synchronized GuildMapOverlayPayload payload() {
        return payload;
    }

    public static synchronized GuildMapOverlayPayload.ChunkOverlayView chunkAt(int chunkX, int chunkZ) {
        return chunkIndex.get(chunkKey(chunkX, chunkZ));
    }

    public static synchronized void invalidate() {
        invalidated = true;
    }

    public static synchronized void requestIfNeeded(
            String dimensionId,
            GuildMapCamera camera,
            int viewportWidth,
            int viewportHeight
    ) {
        if (dimensionId == null || dimensionId.isBlank()) {
            return;
        }

        int centerChunkX = (int) Math.floor(camera.centerBlockX()) >> 4;
        int centerChunkZ = (int) Math.floor(camera.centerBlockZ()) >> 4;
        int visibleBlocksX = Math.max(1, camera.maximumVisibleBlockX(viewportWidth) - camera.minimumVisibleBlockX(viewportWidth));
        int visibleBlocksZ = Math.max(1, camera.maximumVisibleBlockZ(viewportHeight) - camera.minimumVisibleBlockZ(viewportHeight));
        int desiredRadius = Math.max(3, Math.min(32, Math.max(visibleBlocksX, visibleBlocksZ) / 32 + 4));
        long now = System.nanoTime();
        boolean missing = payload == null || !dimensionId.equals(payload.dimensionId());
        boolean moved = !dimensionId.equals(requestedDimension)
                || Math.abs(centerChunkX - requestedCenterChunkX) > Math.max(2, requestedRadius / 3)
                || Math.abs(centerChunkZ - requestedCenterChunkZ) > Math.max(2, requestedRadius / 3);
        boolean expanded = desiredRadius > requestedRadius;
        long refreshInterval = payload != null && !payload.members().isEmpty()
                ? MEMBER_REFRESH_NANOS
                : PERIODIC_REFRESH_NANOS;
        boolean stale = now - lastRequestNanos >= refreshInterval;

        if (!(invalidated || missing || moved || expanded || stale)
                || now - lastRequestNanos < MIN_REQUEST_INTERVAL_NANOS) {
            return;
        }

        long requestId = nextRequestId++;
        requestedDimension = dimensionId;
        requestedCenterChunkX = centerChunkX;
        requestedCenterChunkZ = centerChunkZ;
        requestedRadius = desiredRadius;
        lastRequestNanos = now;
        invalidated = false;
        ClientPacketDistributor.sendToServer(new GuildMapOverlayRequestPayload(
                dimensionId,
                centerChunkX,
                centerChunkZ,
                desiredRadius,
                requestId
        ));
    }

    public static synchronized void clear() {
        payload = null;
        chunkIndex = Map.of();
        nextRequestId = 1L;
        lastRequestNanos = 0L;
        requestedCenterChunkX = Integer.MIN_VALUE;
        requestedCenterChunkZ = Integer.MIN_VALUE;
        requestedRadius = 0;
        requestedDimension = "";
        invalidated = false;
    }

    private static long chunkKey(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }
}
