package net.zic.guildengine.client.ui;

import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.network.payload.TerritoryMapRequestPayload;

public final class TerritoryMapRequestScheduler {

    private static final long SAFETY_MARGIN_MILLIS = 25L;

    private static long sequence;
    private static long lastSentAtNanos;
    private static PendingRequest pending;

    private TerritoryMapRequestScheduler() {
    }

    public static TerritoryMapViewState enqueue(
            TerritoryMapViewState requestedState,
            int cooldownMillis,
            boolean force
    ) {
        if (!force && pending != null && pending.state().sameMapWindow(requestedState)) {
            return pending.state();
        }

        sequence = Math.max(sequence, requestedState.requestId()) + 1L;
        TerritoryMapViewState acceptedState = requestedState.withRequestId(sequence);
        pending = new PendingRequest(acceptedState, Math.max(0, cooldownMillis));
        flush();
        return acceptedState;
    }

    public static void flush() {
        PendingRequest request = pending;
        if (request == null) {
            return;
        }

        long now = System.nanoTime();
        long intervalNanos = (request.cooldownMillis() + SAFETY_MARGIN_MILLIS) * 1_000_000L;
        if (lastSentAtNanos != 0L && now - lastSentAtNanos < intervalNanos) {
            return;
        }

        TerritoryMapViewState state = request.state();
        ClientPacketDistributor.sendToServer(new TerritoryMapRequestPayload(
                state.dimensionId(),
                state.centerChunkX(),
                state.centerChunkZ(),
                state.radius(),
                state.requestId()
        ));
        lastSentAtNanos = now;
        pending = null;
    }

    public static void cancelPending() {
        pending = null;
    }

    public static void reset() {
        sequence = 0L;
        lastSentAtNanos = 0L;
        pending = null;
    }

    private record PendingRequest(
            TerritoryMapViewState state,
            int cooldownMillis
    ) {
    }
}
