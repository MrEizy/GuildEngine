package net.zic.guildengine.api.territory;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.zic.guildengine.territory.TerritoryAnchor;
import net.zic.guildengine.territory.TerritoryManager;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;


public final class TerritoryApi {

    private static final List<TerritoryIntegrationListener> LISTENERS =
            new CopyOnWriteArrayList<>();

    private TerritoryApi() {
    }

    public static Optional<TerritoryInfluenceContext> findInfluenceAt(
            ServerLevel level,
            BlockPos position
    ) {
        return TerritoryManager.get(level.getServer())
                .findInfluenceAt(level, position, null);
    }

    public static Optional<TerritoryInfluenceContext> findInfluenceAt(
            ServerPlayer viewer,
            BlockPos position
    ) {
        return TerritoryManager.get(viewer.level().getServer())
                .findInfluenceAt(viewer.level(), position, viewer.getUUID());
    }

    public static Optional<TerritoryInfluenceContext> findInfluenceFor(
            ServerPlayer viewer
    ) {
        return findInfluenceAt(viewer, viewer.blockPosition());
    }

    public static List<TerritoryInfluenceContext> findInfluencesAt(
            ServerLevel level,
            BlockPos position
    ) {
        return TerritoryManager.get(level.getServer())
                .findInfluencesAt(level, position, null);
    }

    public static List<TerritoryInfluenceContext> findInfluencesAt(
            ServerPlayer viewer,
            BlockPos position
    ) {
        return TerritoryManager.get(viewer.level().getServer())
                .findInfluencesAt(viewer.level(), position, viewer.getUUID());
    }

    public static List<TerritoryInfluenceContext> findInfluencesFor(ServerPlayer viewer) {
        return findInfluencesAt(viewer, viewer.blockPosition());
    }

    public static void registerListener(TerritoryIntegrationListener listener) {
        if (listener != null) {
            LISTENERS.add(listener);
        }
    }

    public static void publishAnchorEstablished(TerritoryAnchor anchor) {
        TerritoryAnchorEvent event = eventFrom(anchor);

        for (TerritoryIntegrationListener listener : LISTENERS) {
            listener.onAnchorEstablished(event);
        }
    }

    public static void publishAnchorRemoved(TerritoryAnchor anchor) {
        TerritoryAnchorEvent event = eventFrom(anchor);

        for (TerritoryIntegrationListener listener : LISTENERS) {
            listener.onAnchorRemoved(event);
        }
    }

    public static void publishAnchorUpgraded(TerritoryAnchor anchor) {
        TerritoryAnchorEvent event = eventFrom(anchor);

        for (TerritoryIntegrationListener listener : LISTENERS) {
            listener.onAnchorUpgraded(event);
        }
    }

    public static void publishAnchorRenamed(TerritoryAnchor anchor) {
        TerritoryAnchorEvent event = eventFrom(anchor);

        for (TerritoryIntegrationListener listener : LISTENERS) {
            listener.onAnchorRenamed(event);
        }
    }

    private static TerritoryAnchorEvent eventFrom(TerritoryAnchor anchor) {
        return new TerritoryAnchorEvent(
                anchor.id(),
                anchor.organizationId(),
                anchor.displayName(),
                anchor.dimensionId(),
                anchor.position(),
                anchor.tierLevel(),
                anchor.radiusChunks(),
                anchor.sourceBlockId()
        );
    }
}
