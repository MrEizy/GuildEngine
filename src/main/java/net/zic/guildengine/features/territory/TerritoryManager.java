package net.zic.guildengine.features.territory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.features.activity.OrganizationActivityCategory;
import net.zic.guildengine.features.activity.OrganizationActivityLogger;
import net.zic.guildengine.features.alliance.AllianceManager;
import net.zic.guildengine.api.territory.TerritoryApi;
import net.zic.guildengine.api.territory.TerritoryInfluenceContext;
import net.zic.guildengine.api.territory.TerritoryRelationship;
import net.zic.guildengine.content.block.custom.OrganizationFlagBlockEntity;
import net.zic.guildengine.data.GuildEngineSavedData;
import net.zic.guildengine.network.OrganizationDashboardSync;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.tier.OrganizationTierCatalog;
import net.zic.guildengine.util.GuildEngineProfiler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class TerritoryManager {

    public static final int MIN_FLAG_NAME_LENGTH = 2;
    public static final int MAX_FLAG_NAME_LENGTH = 32;

    private static final Comparator<TerritoryAnchor> PRIMARY_INFLUENCE_ORDER = Comparator
            .comparingInt(TerritoryAnchor::tierLevel).reversed()
            .thenComparingLong(TerritoryAnchor::placedAt)
            .thenComparing(anchor -> anchor.id().toString());

    private final MinecraftServer server;
    private final GuildEngineSavedData data;

    private TerritoryManager(MinecraftServer server, GuildEngineSavedData data) {
        this.server = server;
        this.data = data;
    }

    public static TerritoryManager get(MinecraftServer server) {
        return new TerritoryManager(server, GuildEngineSavedData.get(server));
    }

    public int maximumStandardsFor(Organization organization) {
        return Math.min(
                Config.MAX_FLAGS_PER_ORGANIZATION.get(),
                OrganizationTierCatalog.current(organization).maximumStandards()
        );
    }

    public List<TerritoryAnchor> anchorsFor(UUID organizationId) {
        pruneLoadedMissingStandards();
        return data.territoryAnchors().stream()
                .filter(anchor -> anchor.organizationId().equals(organizationId))
                .sorted(Comparator.comparingLong(TerritoryAnchor::placedAt))
                .toList();
    }

    public Optional<TerritoryAnchor> findAnchor(UUID anchorId) {
        pruneLoadedMissingStandards();
        return data.findTerritoryAnchor(anchorId);
    }

    public Optional<TerritoryAnchor> findAnchorAt(ServerLevel level, BlockPos position) {
        pruneLoadedMissingStandards();
        String dimensionId = dimensionId(level);

        return data.territoryAnchors().stream()
                .filter(anchor -> anchor.isInDimension(dimensionId))
                .filter(anchor -> anchor.position().equals(position))
                .findFirst();
    }

    public List<TerritoryAnchor> findInfluencingAnchors(ServerLevel level, BlockPos position) {
        String dimensionId = dimensionId(level);
        ChunkPos chunk = chunkAt(position);

        return data.findInfluencingTerritoryAnchors(dimensionId, chunk).stream()
                .sorted(PRIMARY_INFLUENCE_ORDER)
                .toList();
    }

    public List<TerritoryAnchor> findAnchorsIntersecting(
            String dimensionId,
            int minimumChunkX,
            int maximumChunkX,
            int minimumChunkZ,
            int maximumChunkZ
    ) {
        return data.findTerritoryAnchorsIntersecting(
                        dimensionId,
                        minimumChunkX,
                        maximumChunkX,
                        minimumChunkZ,
                        maximumChunkZ
                ).stream()
                .sorted(PRIMARY_INFLUENCE_ORDER)
                .toList();
    }

    public TerritoryRelationship relationshipFor(UUID controllingOrganizationId, UUID viewerPlayerId) {
        Optional<Organization> organization = data.findById(controllingOrganizationId);
        return organization
                .map(value -> resolveRelationship(value, viewerOrganizationId(viewerPlayerId)))
                .orElse(TerritoryRelationship.UNAFFILIATED);
    }

    public Optional<TerritoryAnchor> findInfluencingAnchor(ServerLevel level, BlockPos position) {
        return findInfluencingAnchors(level, position).stream().findFirst();
    }

    public List<TerritoryInfluenceContext> findInfluencesAt(
            ServerLevel level,
            BlockPos position,
            UUID viewerPlayerId
    ) {
        return GuildEngineProfiler.measure("territory_query", () -> {
            UUID viewerOrganizationId = viewerOrganizationId(viewerPlayerId);
            List<TerritoryInfluenceContext> contexts = new ArrayList<>();

            for (TerritoryAnchor anchor : findInfluencingAnchors(level, position)) {
                createInfluenceContext(anchor, position, viewerOrganizationId, null)
                        .ifPresent(contexts::add);
            }

            return List.copyOf(contexts);
        });
    }

    public Optional<TerritoryInfluenceContext> findInfluenceAt(
            ServerLevel level,
            BlockPos position,
            UUID viewerPlayerId
    ) {
        return findInfluencesAt(level, position, viewerPlayerId).stream().findFirst();
    }

    public InfluenceQuery createInfluenceQuery(ServerLevel level, UUID viewerPlayerId) {
        return new InfluenceQuery(level, viewerPlayerId);
    }

    public final class InfluenceQuery {

        private final String dimensionId;
        private final UUID viewerOrganizationId;
        private final Map<UUID, TerritoryRelationship> relationshipCache = new HashMap<>();

        private InfluenceQuery(ServerLevel level, UUID viewerPlayerId) {
            this.dimensionId = TerritoryManager.dimensionId(level);
            this.viewerOrganizationId = viewerOrganizationId(viewerPlayerId);
        }

        public List<TerritoryInfluenceContext> findInfluencesAt(BlockPos position) {
            return GuildEngineProfiler.measure("territory_query", () -> {
                ChunkPos chunk = chunkAt(position);
                List<TerritoryInfluenceContext> contexts = new ArrayList<>();

                data.findInfluencingTerritoryAnchors(dimensionId, chunk).stream()
                        .sorted(PRIMARY_INFLUENCE_ORDER)
                        .forEach(anchor -> createInfluenceContext(anchor, position, viewerOrganizationId, relationshipCache)
                                .ifPresent(contexts::add));

                return List.copyOf(contexts);
            });
        }
    }

    public PlacementStatus checkPlacement(
            ServerPlayer player,
            ServerLevel level,
            BlockPos position
    ) {
        if (!Config.ENABLE_TERRITORY.get()) {
            return PlacementStatus.FEATURE_DISABLED;
        }

        Optional<Organization> organizationResult = data.findByMember(player.getUUID());
        if (organizationResult.isEmpty()) {
            return PlacementStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = organizationResult.get();
        if (!organization.hasPermission(player.getUUID(), OrganizationPermission.CLAIM_TERRITORY)) {
            return PlacementStatus.NO_PERMISSION;
        }

        if (anchorsFor(organization.id()).size() >= maximumStandardsFor(organization)) {
            return PlacementStatus.FLAG_LIMIT_REACHED;
        }

        if (!Config.ALLOW_OVERLAPPING_INFLUENCE.get() && overlapsForeignTerritory(
                organization.id(),
                dimensionId(level),
                position,
                TerritoryTier.TIER_I
        )) {
            return PlacementStatus.OVERLAPS_FOREIGN_TERRITORY;
        }

        return PlacementStatus.SUCCESS;
    }

    public PlacementStatus establishAnchor(
            ServerPlayer player,
            ServerLevel level,
            BlockPos position,
            OrganizationFlagBlockEntity blockEntity
    ) {
        PlacementStatus status = checkPlacement(player, level, position);
        if (status != PlacementStatus.SUCCESS) {
            return status;
        }

        Organization organization = data.findByMember(player.getUUID()).orElseThrow();
        TerritoryAnchor anchor = TerritoryAnchor.create(
                organization.id(),
                dimensionId(level),
                position,
                player.getUUID(),
                TerritoryAnchor.BUILT_IN_STANDARD_BLOCK_ID
        );

        data.addTerritoryAnchor(anchor);
        blockEntity.bind(anchor, organization.emblem());
        OrganizationActivityLogger.record(
                organization,
                OrganizationActivityCategory.TERRITORY,
                "standard_placed",
                player.getUUID(),
                player.getName().getString(),
                anchor.displayName(),
                anchor.dimensionId() + " " + anchor.x() + ", " + anchor.y() + ", " + anchor.z()
        );

        TerritoryApi.publishAnchorEstablished(anchor);
        refreshOrganization(organization);
        return PlacementStatus.SUCCESS;
    }

    public PlacementStatus establishTaggedStandard(
            ServerPlayer player,
            ServerLevel level,
            BlockPos position,
            String sourceBlockId
    ) {
        PlacementStatus status = checkPlacement(player, level, position);
        if (status != PlacementStatus.SUCCESS) {
            return status;
        }

        Organization organization = data.findByMember(player.getUUID()).orElseThrow();
        TerritoryAnchor anchor = TerritoryAnchor.create(
                organization.id(),
                dimensionId(level),
                position,
                player.getUUID(),
                sourceBlockId
        );

        data.addTerritoryAnchor(anchor);
        OrganizationActivityLogger.record(
                organization,
                OrganizationActivityCategory.TERRITORY,
                "standard_placed",
                player.getUUID(),
                player.getName().getString(),
                anchor.displayName(),
                anchor.dimensionId() + " " + anchor.x() + ", " + anchor.y() + ", " + anchor.z()
        );
        TerritoryApi.publishAnchorEstablished(anchor);
        refreshOrganization(organization);
        return PlacementStatus.SUCCESS;
    }

    public UpgradeStatus upgradeAnchor(ServerPlayer player, UUID anchorId) {
        if (!Config.ENABLE_TERRITORY.get()) {
            return UpgradeStatus.FEATURE_DISABLED;
        }

        Optional<Organization> organizationResult = data.findByMember(player.getUUID());
        if (organizationResult.isEmpty()) {
            return UpgradeStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = organizationResult.get();
        if (!organization.hasPermission(player.getUUID(), OrganizationPermission.CLAIM_TERRITORY)) {
            return UpgradeStatus.NO_PERMISSION;
        }

        Optional<TerritoryAnchor> anchorResult = findAnchor(anchorId);
        if (anchorResult.isEmpty()) {
            return UpgradeStatus.ANCHOR_NOT_FOUND;
        }

        TerritoryAnchor anchor = anchorResult.get();
        if (!anchor.organizationId().equals(organization.id())) {
            return UpgradeStatus.NOT_OWNED;
        }

        Optional<TerritoryTier> nextTierResult = anchor.tier().next();
        if (nextTierResult.isEmpty()) {
            return UpgradeStatus.MAXIMUM_TIER;
        }

        TerritoryTier nextTier = nextTierResult.get();
        if (!Config.ALLOW_OVERLAPPING_INFLUENCE.get() && overlapsForeignTerritory(
                organization.id(),
                anchor.dimensionId(),
                anchor.position(),
                nextTier
        )) {
            return UpgradeStatus.OVERLAPS_FOREIGN_TERRITORY;
        }

        TerritoryAnchor upgraded = anchor.withTier(nextTier);
        data.updateTerritoryAnchor(upgraded);
        OrganizationActivityLogger.record(
                organization,
                OrganizationActivityCategory.TERRITORY,
                "standard_upgraded",
                player.getUUID(),
                player.getName().getString(),
                upgraded.displayName(),
                anchor.tier().displayName() + " → " + nextTier.displayName()
        );

        if (dimensionId(player.level()).equals(upgraded.dimensionId())
                && player.level().getBlockEntity(upgraded.position()) instanceof OrganizationFlagBlockEntity blockEntity) {
            blockEntity.bind(upgraded, organization.emblem());
        }

        TerritoryApi.publishAnchorUpgraded(upgraded);
        refreshOrganization(organization);
        return UpgradeStatus.SUCCESS;
    }

    public RenameStatus renameAnchor(ServerPlayer player, UUID anchorId, String requestedName) {
        if (!Config.ENABLE_TERRITORY.get()) {
            return RenameStatus.FEATURE_DISABLED;
        }

        Optional<Organization> organizationResult = data.findByMember(player.getUUID());
        if (organizationResult.isEmpty()) {
            return RenameStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = organizationResult.get();
        if (!organization.hasPermission(player.getUUID(), OrganizationPermission.CLAIM_TERRITORY)) {
            return RenameStatus.NO_PERMISSION;
        }

        Optional<TerritoryAnchor> anchorResult = findAnchor(anchorId);
        if (anchorResult.isEmpty()) {
            return RenameStatus.ANCHOR_NOT_FOUND;
        }

        TerritoryAnchor anchor = anchorResult.get();
        if (!anchor.organizationId().equals(organization.id())) {
            return RenameStatus.NOT_OWNED;
        }

        String name = requestedName == null ? "" : requestedName.strip();
        if (name.length() < MIN_FLAG_NAME_LENGTH || name.length() > MAX_FLAG_NAME_LENGTH
                || name.chars().anyMatch(Character::isISOControl)) {
            return RenameStatus.INVALID_NAME;
        }

        if (anchor.displayName().equals(name)) {
            return RenameStatus.NO_CHANGE;
        }

        TerritoryAnchor renamed = anchor.withDisplayName(name);
        data.updateTerritoryAnchor(renamed);
        OrganizationActivityLogger.record(
                organization,
                OrganizationActivityCategory.TERRITORY,
                "standard_renamed",
                player.getUUID(),
                player.getName().getString(),
                name,
                anchor.displayName()
        );

        if (dimensionId(player.level()).equals(renamed.dimensionId())
                && player.level().getBlockEntity(renamed.position()) instanceof OrganizationFlagBlockEntity blockEntity) {
            blockEntity.bind(renamed, organization.emblem());
        }

        TerritoryApi.publishAnchorRenamed(renamed);
        refreshOrganization(organization);
        return RenameStatus.SUCCESS;
    }

    public void syncOrganizationEmblem(Organization organization) {
        for (TerritoryAnchor anchor : anchorsFor(organization.id())) {
            if (!anchor.usesBuiltInStandard()) {
                continue;
            }
            for (ServerLevel level : server.getAllLevels()) {
                if (!dimensionId(level).equals(anchor.dimensionId()) || !level.hasChunkAt(anchor.position())) {
                    continue;
                }

                if (level.getBlockEntity(anchor.position()) instanceof OrganizationFlagBlockEntity blockEntity) {
                    blockEntity.bind(anchor, organization.emblem());
                }
            }
        }

        refreshOrganization(organization);
    }

    public boolean mayBreakStandard(ServerPlayer player, ServerLevel level, BlockPos position) {
        if (!Config.PROTECT_FLAGS_FROM_OUTSIDERS.get()) {
            return true;
        }

        Optional<TerritoryAnchor> anchorResult = findAnchorAt(level, position);
        if (anchorResult.isEmpty()) {
            return true;
        }

        Optional<Organization> organizationResult = data.findById(anchorResult.get().organizationId());
        if (organizationResult.isEmpty()) {
            return true;
        }

        Organization organization = organizationResult.get();
        return organization.containsMember(player.getUUID())
                && organization.hasPermission(player.getUUID(), OrganizationPermission.CLAIM_TERRITORY);
    }

    public boolean mayBreakFlag(ServerPlayer player, ServerLevel level, BlockPos position) {
        return mayBreakStandard(player, level, position);
    }

    public void removeAnchorsForOrganization(UUID organizationId) {
        List<TerritoryAnchor> anchors = List.copyOf(anchorsFor(organizationId));
        if (anchors.isEmpty()) {
            return;
        }

        for (TerritoryAnchor anchor : anchors) {
            data.removeTerritoryAnchor(anchor.id());
            TerritoryApi.publishAnchorRemoved(anchor);
        }

        data.findById(organizationId).ifPresent(this::refreshOrganization);
    }

    public Optional<TerritoryAnchor> removeAnchorAt(ServerLevel level, BlockPos position) {
        return findAnchorAt(level, position).flatMap(anchor -> removeAnchor(anchor.id()));
    }

    public Optional<TerritoryAnchor> removeAnchor(UUID anchorId) {
        Optional<TerritoryAnchor> removed = data.removeTerritoryAnchor(anchorId);
        if (removed.isEmpty()) {
            return Optional.empty();
        }

        TerritoryAnchor anchor = removed.get();
        TerritoryApi.publishAnchorRemoved(anchor);
        data.findById(anchor.organizationId()).ifPresent(this::refreshOrganization);
        return removed;
    }

    private void pruneLoadedMissingStandards() {
        List<TerritoryAnchor> missing = data.territoryAnchors().stream()
                .filter(anchor -> !standardExistsWhenLoaded(anchor))
                .toList();

        for (TerritoryAnchor anchor : missing) {
            removeAnchor(anchor.id());
        }
    }

    private boolean standardExistsWhenLoaded(TerritoryAnchor anchor) {
        for (ServerLevel level : server.getAllLevels()) {
            if (!dimensionId(level).equals(anchor.dimensionId())) {
                continue;
            }
            if (!level.hasChunkAt(anchor.position())) {
                return true;
            }
            String blockId = BuiltInRegistries.BLOCK.getKey(level.getBlockState(anchor.position()).getBlock()).toString();
            return anchor.sourceBlockId().equals(blockId);
        }
        return true;
    }

    private boolean overlapsForeignTerritory(
            UUID organizationId,
            String dimensionId,
            BlockPos proposedPosition,
            TerritoryTier proposedTier
    ) {
        ChunkPos proposedCenter = chunkAt(proposedPosition);
        int proposedRadius = proposedTier.radiusChunks();

        for (TerritoryAnchor anchor : data.territoryAnchors()) {
            if (!anchor.isInDimension(dimensionId)
                    || anchor.organizationId().equals(organizationId)) {
                continue;
            }

            ChunkPos existingCenter = anchor.centerChunk();
            int existingRadius = anchor.radiusChunks();
            boolean overlapsX = Math.abs(proposedCenter.x() - existingCenter.x())
                    <= proposedRadius + existingRadius;
            boolean overlapsZ = Math.abs(proposedCenter.z() - existingCenter.z())
                    <= proposedRadius + existingRadius;

            if (overlapsX && overlapsZ) {
                return true;
            }
        }
        return false;
    }

    private Optional<TerritoryInfluenceContext> createInfluenceContext(
            TerritoryAnchor anchor,
            BlockPos position,
            UUID viewerOrganizationId,
            Map<UUID, TerritoryRelationship> relationshipCache
    ) {
        Optional<Organization> organizationResult = data.findById(anchor.organizationId());
        if (organizationResult.isEmpty()) {
            return Optional.empty();
        }

        Organization organization = organizationResult.get();
        TerritoryRelationship relationship = relationshipCache == null
                ? resolveRelationship(organization, viewerOrganizationId)
                : relationshipCache.computeIfAbsent(
                        organization.id(),
                        ignored -> resolveRelationship(organization, viewerOrganizationId)
                );
        double distance = Math.sqrt(anchor.position().distSqr(position));

        return Optional.of(new TerritoryInfluenceContext(
                anchor.id(),
                organization.id(),
                organization.name(),
                anchor.displayName(),
                anchor.dimensionId(),
                anchor.position(),
                anchor.tierLevel(),
                anchor.radiusChunks(),
                anchor.coveredChunkCount(),
                distance,
                relationship,
                anchor.sourceBlockId()
        ));
    }

    private UUID viewerOrganizationId(UUID viewerPlayerId) {
        if (viewerPlayerId == null) {
            return null;
        }
        return data.findByMember(viewerPlayerId)
                .map(Organization::id)
                .orElse(null);
    }

    private TerritoryRelationship resolveRelationship(Organization controllingOrganization, UUID viewerOrganizationId) {
        if (viewerOrganizationId == null) {
            return TerritoryRelationship.UNAFFILIATED;
        }

        if (viewerOrganizationId.equals(controllingOrganization.id())) {
            return TerritoryRelationship.MEMBER;
        }

        boolean allied = AllianceManager.get(server)
                .findAlliancesFor(controllingOrganization.id())
                .stream()
                .anyMatch(alliance -> alliance.involves(viewerOrganizationId));

        return allied ? TerritoryRelationship.ALLIED : TerritoryRelationship.FOREIGN;
    }

    private void refreshOrganization(Organization organization) {
        Set<UUID> targets = new LinkedHashSet<>();
        OrganizationDashboardSync.addOrganizationMembers(targets, organization);
        OrganizationDashboardSync.silentlyRefreshOnlinePlayersTerritoryPanel(server, targets);
    }

    private static ChunkPos chunkAt(BlockPos position) {
        return new ChunkPos(position.getX() >> 4, position.getZ() >> 4);
    }

    public static String dimensionId(ServerLevel level) {
        return level.dimension().identifier().toString();
    }

    public enum PlacementStatus {
        SUCCESS,
        FEATURE_DISABLED,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        FLAG_LIMIT_REACHED,
        OVERLAPS_FOREIGN_TERRITORY
    }

    public enum UpgradeStatus {
        SUCCESS,
        FEATURE_DISABLED,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        ANCHOR_NOT_FOUND,
        NOT_OWNED,
        MAXIMUM_TIER,
        OVERLAPS_FOREIGN_TERRITORY
    }

    public enum RenameStatus {
        SUCCESS,
        FEATURE_DISABLED,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        ANCHOR_NOT_FOUND,
        NOT_OWNED,
        INVALID_NAME,
        NO_CHANGE
    }
}
