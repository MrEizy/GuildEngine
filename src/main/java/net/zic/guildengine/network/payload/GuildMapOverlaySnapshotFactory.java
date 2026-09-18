package net.zic.guildengine.network.payload;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.zic.guildengine.api.territory.TerritoryInfluenceContext;
import net.zic.guildengine.api.territory.map.TerritoryMapApi;
import net.zic.guildengine.api.territory.map.TerritoryMapQuery;
import net.zic.guildengine.data.GuildEngineSavedData;
import net.zic.guildengine.features.territory.TerritoryAnchor;
import net.zic.guildengine.features.territory.TerritoryManager;
import net.zic.guildengine.features.territory.map.TerritoryMapDimensionAccess;
import net.zic.guildengine.features.territory.map.TerritoryMapExplorationManager;
import net.zic.guildengine.features.territory.map.TerritoryMapWaypointManager;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.service.organization.OrganizationServices;
import net.zic.guildengine.util.GuildEngineGuardrails;

import java.util.ArrayList;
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
        List<String> availableDimensions = TerritoryMapDimensionAccess.availableDimensions(
                player,
                territoryManager,
                viewerOrganization
        );
        ServerLevel level = TerritoryMapDimensionAccess.resolve(player, request.dimensionId(), availableDimensions);
        String dimensionId = TerritoryManager.dimensionId(level);
        int radius = GuildEngineGuardrails.clampTerritoryMapRadius(request.radius());
        int centerChunkX = request.centerChunkX();
        int centerChunkZ = request.centerChunkZ();
        int sampleY = Math.max(level.getMinY(), Math.min(level.getMaxY() - 1, player.blockPosition().getY()));
        TerritoryManager.InfluenceQuery influenceQuery = territoryManager.createInfluenceQuery(level, player.getUUID());
        Map<UUID, OrganizationDashboardPayload.EmblemView> emblemCache = new HashMap<>();
        List<GuildMapOverlayPayload.ChunkOverlayView> chunks = new ArrayList<>();

        for (int chunkZ = centerChunkZ - radius; chunkZ <= centerChunkZ + radius; chunkZ++) {
            for (int chunkX = centerChunkX - radius; chunkX <= centerChunkX + radius; chunkX++) {
                if (!explorationManager.isExplored(player, dimensionId, chunkX, chunkZ)) {
                    continue;
                }
                List<TerritoryInfluenceContext> influences = influenceQuery.findInfluencesAt(
                        new BlockPos(chunkX << 4, sampleY, chunkZ << 4)
                );
                if (influences.isEmpty()) {
                    continue;
                }

                TerritoryInfluenceContext primary = influences.getFirst();
                OrganizationDashboardPayload.EmblemView emblem = emblemCache.computeIfAbsent(
                        primary.organizationId(),
                        organizationId -> services.organizations().findOrganizationById(organizationId)
                                .map(organization -> OrganizationDashboardPayload.EmblemView.from(organization.emblem()))
                                .orElse(OrganizationDashboardPayload.EmblemView.defaultView())
                );
                chunks.add(new GuildMapOverlayPayload.ChunkOverlayView(
                        chunkX,
                        chunkZ,
                        primary.viewerRelationship().name(),
                        primary.organizationName(),
                        primary.anchorName(),
                        primary.anchorId().toString(),
                        primary.tier(),
                        influences.size(),
                        influences.stream().map(TerritoryInfluenceContext::organizationId).distinct().count() > 1L,
                        influenceStrength(chunkX, chunkZ, primary.centerChunkX(), primary.centerChunkZ(), primary.radiusChunks()),
                        emblem
                ));
            }
        }

        List<GuildMapOverlayPayload.StandardView> standards = GuildEngineSavedData.get(player.level().getServer())
                .territoryAnchors()
                .stream()
                .filter(anchor -> dimensionId.equals(anchor.dimensionId()))
                .filter(anchor -> within(anchor, centerChunkX, centerChunkZ, radius))
                .filter(anchor -> explorationManager.isExplored(player, dimensionId, anchor.x() >> 4, anchor.z() >> 4))
                .map(anchor -> standardView(anchor, level, player, territoryManager, services, emblemCache))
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
                .filter(poi -> explorationManager.isExplored(
                        player,
                        dimensionId,
                        poi.position().getX() >> 4,
                        poi.position().getZ() >> 4
                ))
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
                pois
        );
    }

    private static GuildMapOverlayPayload.StandardView standardView(
            TerritoryAnchor anchor,
            ServerLevel level,
            ServerPlayer viewer,
            TerritoryManager territoryManager,
            OrganizationServices services,
            Map<UUID, OrganizationDashboardPayload.EmblemView> emblemCache
    ) {
        TerritoryInfluenceContext context = territoryManager.findInfluencesAt(level, anchor.position(), viewer.getUUID())
                .stream()
                .filter(influence -> influence.anchorId().equals(anchor.id()))
                .findFirst()
                .orElse(null);
        Organization organization = services.organizations().findOrganizationById(anchor.organizationId()).orElse(null);
        OrganizationDashboardPayload.EmblemView emblem = emblemCache.computeIfAbsent(
                anchor.organizationId(),
                organizationId -> organization == null
                        ? OrganizationDashboardPayload.EmblemView.defaultView()
                        : OrganizationDashboardPayload.EmblemView.from(organization.emblem())
        );

        return new GuildMapOverlayPayload.StandardView(
                anchor.id().toString(),
                anchor.displayName(),
                organization == null ? "" : organization.name(),
                context == null ? "NONE" : context.viewerRelationship().name(),
                anchor.x(),
                anchor.y(),
                anchor.z(),
                anchor.tierLevel(),
                anchor.radiusChunks(),
                emblem
        );
    }

    private static boolean within(TerritoryAnchor anchor, int centerChunkX, int centerChunkZ, int radius) {
        int chunkX = anchor.x() >> 4;
        int chunkZ = anchor.z() >> 4;
        return chunkX >= centerChunkX - radius
                && chunkX <= centerChunkX + radius
                && chunkZ >= centerChunkZ - radius
                && chunkZ <= centerChunkZ + radius;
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
}
