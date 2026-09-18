package net.zic.guildengine.network.payload;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.zic.guildengine.api.territory.TerritoryRelationship;
import net.zic.guildengine.api.territory.map.TerritoryMapApi;
import net.zic.guildengine.api.territory.map.TerritoryMapQuery;
import net.zic.guildengine.features.territory.TerritoryAnchor;
import net.zic.guildengine.features.territory.TerritoryManager;
import net.zic.guildengine.features.territory.map.TerritoryMapDimensionAccess;
import net.zic.guildengine.features.territory.map.TerritoryMapExplorationManager;
import net.zic.guildengine.features.territory.map.TerritoryMapWaypointManager;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.service.organization.OrganizationServices;
import net.zic.guildengine.util.GuildEngineGuardrails;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class GuildMapOverlaySnapshotFactory {

    private GuildMapOverlaySnapshotFactory() {
    }

    public static GuildMapOverlayPayload create(ServerPlayer player, GuildMapOverlayRequestPayload request) {
        OrganizationServices services = OrganizationServices.forServer(player.level().getServer());
        TerritoryManager territoryManager = services.territory();
        TerritoryMapExplorationManager explorationManager = TerritoryMapExplorationManager.get(player.level().getServer());
        Optional<Organization> viewerOrganization = services.organizations().findOrganizationForPlayer(player.getUUID());
        List<String> availableDimensions = TerritoryMapDimensionAccess.availableDimensions(player, territoryManager, viewerOrganization);
        ServerLevel level = TerritoryMapDimensionAccess.resolve(player, request.dimensionId(), availableDimensions);
        String dimensionId = TerritoryManager.dimensionId(level);
        int radius = GuildEngineGuardrails.clampTerritoryMapRadius(request.radius());
        int centerChunkX = request.centerChunkX();
        int centerChunkZ = request.centerChunkZ();
        int minimumChunkX = centerChunkX - radius;
        int maximumChunkX = centerChunkX + radius;
        int minimumChunkZ = centerChunkZ - radius;
        int maximumChunkZ = centerChunkZ + radius;
        UUID viewerOrganizationId = viewerOrganization.map(Organization::id).orElse(null);
        Map<UUID, OrganizationDashboardPayload.EmblemView> emblemCache = new HashMap<>();
        Map<UUID, TerritoryRelationship> relationshipCache = new HashMap<>();

        List<AnchorOverlay> anchors = territoryManager.findAnchorsIntersecting(
                        dimensionId,
                        minimumChunkX,
                        maximumChunkX,
                        minimumChunkZ,
                        maximumChunkZ
                ).stream()
                .map(anchor -> overlayFor(anchor, player, territoryManager, services, emblemCache, relationshipCache))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .toList();

        Map<Long, List<AnchorOverlay>> influencesByChunk = new HashMap<>();
        for (AnchorOverlay overlay : anchors) {
            TerritoryAnchor anchor = overlay.anchor();
            boolean ownTerritory = viewerOrganizationId != null && viewerOrganizationId.equals(anchor.organizationId());
            int fromX = Math.max(minimumChunkX, anchor.minimumChunkX());
            int toX = Math.min(maximumChunkX, anchor.maximumChunkX());
            int fromZ = Math.max(minimumChunkZ, anchor.minimumChunkZ());
            int toZ = Math.min(maximumChunkZ, anchor.maximumChunkZ());

            for (int chunkZ = fromZ; chunkZ <= toZ; chunkZ++) {
                for (int chunkX = fromX; chunkX <= toX; chunkX++) {
                    if (!ownTerritory && !explorationManager.isExplored(player, dimensionId, chunkX, chunkZ)) {
                        continue;
                    }
                    influencesByChunk.computeIfAbsent(chunkKey(chunkX, chunkZ), ignored -> new ArrayList<>()).add(overlay);
                }
            }
        }

        List<GuildMapOverlayPayload.ChunkOverlayView> chunks = influencesByChunk.entrySet().stream()
                .sorted(Comparator
                        .comparingInt((Map.Entry<Long, List<AnchorOverlay>> entry) -> chunkZ(entry.getKey()))
                        .thenComparingInt(entry -> chunkX(entry.getKey())))
                .map(entry -> chunkView(chunkX(entry.getKey()), chunkZ(entry.getKey()), entry.getValue()))
                .toList();

        List<GuildMapOverlayPayload.StandardView> standards = anchors.stream()
                .filter(overlay -> {
                    TerritoryAnchor anchor = overlay.anchor();
                    boolean own = viewerOrganizationId != null && viewerOrganizationId.equals(anchor.organizationId());
                    return own || explorationManager.isExplored(player, dimensionId, anchor.centerChunk().x(), anchor.centerChunk().z());
                })
                .map(GuildMapOverlaySnapshotFactory::standardView)
                .toList();

        List<OrganizationDashboardPayload.TerritoryMapWaypointView> waypoints = TerritoryMapWaypointManager
                .get(player.level().getServer())
                .waypointsForMap(player, dimensionId, centerChunkX, centerChunkZ, radius)
                .stream()
                .map(waypoint -> new OrganizationDashboardPayload.TerritoryMapWaypointView(
                        waypoint.id().toString(),
                        waypoint.displayName(),
                        waypoint.x(),
                        waypoint.y(),
                        waypoint.z(),
                        waypoint.color()
                ))
                .toList();

        TerritoryMapQuery query = new TerritoryMapQuery(player, level, centerChunkX, centerChunkZ, radius);
        List<OrganizationDashboardPayload.TerritoryMapPoiView> pois = TerritoryMapApi.collectPois(query).stream()
                .filter(poi -> explorationManager.isExplored(player, dimensionId, poi.position().getX() >> 4, poi.position().getZ() >> 4))
                .map(poi -> new OrganizationDashboardPayload.TerritoryMapPoiView(
                        poi.id(),
                        poi.typeId(),
                        poi.label(),
                        poi.detail(),
                        poi.icon().id(),
                        poi.position().getX(),
                        poi.position().getY(),
                        poi.position().getZ(),
                        poi.color()
                ))
                .toList();

        List<GuildMapOverlayPayload.RegionView> regions = TerritoryMapApi.collectRegions(query).stream()
                .map(region -> new GuildMapOverlayPayload.RegionView(
                        region.id(),
                        region.typeId(),
                        region.label(),
                        region.detail(),
                        Math.max(minimumChunkX, region.minimumChunkX()),
                        Math.min(maximumChunkX, region.maximumChunkX()),
                        Math.max(minimumChunkZ, region.minimumChunkZ()),
                        Math.min(maximumChunkZ, region.maximumChunkZ()),
                        region.fillColor(),
                        region.fillAlpha(),
                        region.borderColor(),
                        region.priority()
                ))
                .toList();

        List<GuildMapOverlayPayload.MemberView> members = viewerOrganization
                .map(organization -> organization.members().stream()
                        .filter(member -> !member.playerId().equals(player.getUUID()))
                        .map(member -> player.level().getServer().getPlayerList().getPlayer(member.playerId()))
                        .filter(online -> online != null && dimensionId.equals(TerritoryManager.dimensionId(online.level())))
                        .map(online -> new GuildMapOverlayPayload.MemberView(
                                online.getUUID().toString(),
                                online.getName().getString(),
                                online.blockPosition().getX(),
                                online.blockPosition().getZ(),
                                Math.round(online.getYRot()),
                                organization.emblem().backgroundColor().argb()
                        ))
                        .toList())
                .orElse(List.of());

        return new GuildMapOverlayPayload(
                dimensionId,
                centerChunkX,
                centerChunkZ,
                radius,
                request.requestId(),
                TerritoryManager.dimensionId(player.level()),
                player.blockPosition().getX(),
                player.blockPosition().getZ(),
                Math.round(player.getYRot()),
                availableDimensions,
                chunks,
                standards,
                waypoints,
                pois,
                members,
                regions
        );
    }

    private static Optional<AnchorOverlay> overlayFor(
            TerritoryAnchor anchor,
            ServerPlayer player,
            TerritoryManager territoryManager,
            OrganizationServices services,
            Map<UUID, OrganizationDashboardPayload.EmblemView> emblemCache,
            Map<UUID, TerritoryRelationship> relationshipCache
    ) {
        Optional<Organization> organization = services.organizations().findOrganizationById(anchor.organizationId());
        if (organization.isEmpty()) {
            return Optional.empty();
        }
        TerritoryRelationship relationship = relationshipCache.computeIfAbsent(
                anchor.organizationId(),
                organizationId -> territoryManager.relationshipFor(organizationId, player.getUUID())
        );
        OrganizationDashboardPayload.EmblemView emblem = emblemCache.computeIfAbsent(
                anchor.organizationId(),
                ignored -> OrganizationDashboardPayload.EmblemView.from(organization.get().emblem())
        );
        return Optional.of(new AnchorOverlay(anchor, organization.get().name(), relationship, emblem));
    }

    private static GuildMapOverlayPayload.ChunkOverlayView chunkView(int chunkX, int chunkZ, List<AnchorOverlay> influences) {
        AnchorOverlay primary = influences.getFirst();
        TerritoryAnchor anchor = primary.anchor();
        long organizationCount = influences.stream()
                .map(value -> value.anchor().organizationId())
                .distinct()
                .limit(2)
                .count();
        return new GuildMapOverlayPayload.ChunkOverlayView(
                chunkX,
                chunkZ,
                primary.relationship().name(),
                primary.organizationName(),
                anchor.displayName(),
                anchor.id().toString(),
                anchor.tierLevel(),
                influences.size(),
                organizationCount > 1L,
                influenceStrength(chunkX, chunkZ, anchor.centerChunk().x(), anchor.centerChunk().z(), anchor.radiusChunks()),
                primary.emblem()
        );
    }

    private static GuildMapOverlayPayload.StandardView standardView(AnchorOverlay overlay) {
        TerritoryAnchor anchor = overlay.anchor();
        return new GuildMapOverlayPayload.StandardView(
                anchor.id().toString(),
                anchor.displayName(),
                overlay.organizationName(),
                overlay.relationship().name(),
                anchor.x(),
                anchor.y(),
                anchor.z(),
                anchor.tierLevel(),
                anchor.radiusChunks(),
                overlay.emblem()
        );
    }

    private static int influenceStrength(int chunkX, int chunkZ, int anchorChunkX, int anchorChunkZ, int radius) {
        int acceptedRadius = Math.max(0, radius);
        int distance = Math.max(Math.abs(chunkX - anchorChunkX), Math.abs(chunkZ - anchorChunkZ));
        if (acceptedRadius == 0) {
            return distance == 0 ? 1000 : 0;
        }
        double normalized = 1.0D - distance / (acceptedRadius + 1.0D);
        return Math.max(0, Math.min(1000, (int) Math.round(normalized * 1000.0D)));
    }

    private static long chunkKey(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    private static int chunkX(long key) {
        return (int) (key >> 32);
    }

    private static int chunkZ(long key) {
        return (int) key;
    }

    private record AnchorOverlay(
            TerritoryAnchor anchor,
            String organizationName,
            TerritoryRelationship relationship,
            OrganizationDashboardPayload.EmblemView emblem
    ) {
    }
}
