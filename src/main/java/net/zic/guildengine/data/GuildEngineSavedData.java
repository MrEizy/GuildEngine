package net.zic.guildengine.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.zic.guildengine.GuildEngine;
import net.zic.guildengine.features.alliance.AllianceRequest;
import net.zic.guildengine.features.alliance.OrganizationAlliance;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.features.territory.TerritoryAnchor;
import net.zic.guildengine.features.territory.TerritoryInfluenceIndex;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class GuildEngineSavedData extends SavedData {

    private static final Codec<GuildEngineSavedData> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Organization.CODEC.listOf()
                            .optionalFieldOf("organizations", List.of())
                            .forGetter(GuildEngineSavedData::organizationsForSaving),

                    AllianceRequest.CODEC.listOf()
                            .optionalFieldOf("alliance_requests", List.of())
                            .forGetter(GuildEngineSavedData::allianceRequestsForSaving),

                    OrganizationAlliance.CODEC.listOf()
                            .optionalFieldOf("alliances", List.of())
                            .forGetter(GuildEngineSavedData::alliancesForSaving),

                    TerritoryAnchor.CODEC.listOf()
                            .optionalFieldOf("territory_anchors", List.of())
                            .forGetter(GuildEngineSavedData::territoryAnchorsForSaving)
            ).apply(instance, GuildEngineSavedData::new));

    public static final SavedDataType<GuildEngineSavedData> TYPE =
            new SavedDataType<>(
                    Identifier.fromNamespaceAndPath(GuildEngine.MODID, "organizations"),
                    GuildEngineSavedData::new,
                    CODEC
            );

    private final Map<UUID, Organization> organizations;
    private final Map<UUID, AllianceRequest> allianceRequests;
    private final Map<UUID, OrganizationAlliance> alliances;
    private final Map<UUID, TerritoryAnchor> territoryAnchors;
    private final Map<UUID, UUID> organizationIdsByMember;
    private final Map<String, UUID> organizationIdsByLowerName;
    private final Map<UUID, List<UUID>> organizationIdsByPendingInvite;
    private final TerritoryInfluenceIndex territoryInfluenceIndex;
    private final Map<UUID, Long> missionExpirationSweepWindows;
    private boolean organizationLookupIndexesDirty;

    public GuildEngineSavedData() {
        this.organizations = new LinkedHashMap<>();
        this.allianceRequests = new LinkedHashMap<>();
        this.alliances = new LinkedHashMap<>();
        this.territoryAnchors = new LinkedHashMap<>();
        this.organizationIdsByMember = new HashMap<>();
        this.organizationIdsByLowerName = new HashMap<>();
        this.organizationIdsByPendingInvite = new HashMap<>();
        this.territoryInfluenceIndex = new TerritoryInfluenceIndex(List.of());
        this.missionExpirationSweepWindows = new HashMap<>();
        this.organizationLookupIndexesDirty = true;
    }

    private GuildEngineSavedData(
            List<Organization> savedOrganizations,
            List<AllianceRequest> savedAllianceRequests,
            List<OrganizationAlliance> savedAlliances,
            List<TerritoryAnchor> savedTerritoryAnchors
    ) {
        this.organizations = new LinkedHashMap<>();
        this.allianceRequests = new LinkedHashMap<>();
        this.alliances = new LinkedHashMap<>();
        this.territoryAnchors = new LinkedHashMap<>();
        this.organizationIdsByMember = new HashMap<>();
        this.organizationIdsByLowerName = new HashMap<>();
        this.organizationIdsByPendingInvite = new HashMap<>();

        for (Organization organization : savedOrganizations) {
            organizations.put(organization.id(), organization);
        }

        for (AllianceRequest request : savedAllianceRequests) {
            if (validOrganizationPair(
                    request.senderOrganizationId(),
                    request.targetOrganizationId()
            )) {
                allianceRequests.put(request.id(), request);
            }
        }

        for (OrganizationAlliance alliance : savedAlliances) {
            if (validOrganizationPair(
                    alliance.firstOrganizationId(),
                    alliance.secondOrganizationId()
            )) {
                alliances.put(alliance.id(), alliance);
            }
        }

        for (TerritoryAnchor anchor : savedTerritoryAnchors) {
            if (organizations.containsKey(anchor.organizationId())) {
                territoryAnchors.put(anchor.id(), anchor);
            }
        }

        this.territoryInfluenceIndex = new TerritoryInfluenceIndex(territoryAnchors.values());
        this.missionExpirationSweepWindows = new HashMap<>();
        this.organizationLookupIndexesDirty = true;
        rebuildOrganizationLookupIndexes();
    }

    public static GuildEngineSavedData get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public Collection<Organization> organizations() {
        return Collections.unmodifiableCollection(organizations.values());
    }

    public int organizationCount() {
        return organizations.size();
    }

    public int territoryAnchorCount() {
        return territoryAnchors.size();
    }

    public Collection<AllianceRequest> allianceRequests() {
        return Collections.unmodifiableCollection(allianceRequests.values());
    }

    public Collection<OrganizationAlliance> alliances() {
        return Collections.unmodifiableCollection(alliances.values());
    }

    public Collection<TerritoryAnchor> territoryAnchors() {
        return Collections.unmodifiableCollection(territoryAnchors.values());
    }

    public Optional<Organization> findById(UUID organizationId) {
        return Optional.ofNullable(organizations.get(organizationId));
    }

    public Optional<Organization> findByName(String name) {
        ensureOrganizationLookupIndexes();
        UUID organizationId = organizationIdsByLowerName.get(normalizedName(name));
        return organizationId == null ? Optional.empty() : Optional.ofNullable(organizations.get(organizationId));
    }

    public Optional<Organization> findByMember(UUID playerId) {
        ensureOrganizationLookupIndexes();
        UUID organizationId = organizationIdsByMember.get(playerId);
        return organizationId == null ? Optional.empty() : Optional.ofNullable(organizations.get(organizationId));
    }

    public List<Organization> findOrganizationsWithPendingInvitation(UUID playerId) {
        ensureOrganizationLookupIndexes();
        List<UUID> organizationIds = organizationIdsByPendingInvite.get(playerId);
        if (organizationIds == null || organizationIds.isEmpty()) {
            return List.of();
        }

        List<Organization> matches = new ArrayList<>(organizationIds.size());
        for (UUID organizationId : organizationIds) {
            Organization organization = organizations.get(organizationId);
            if (organization != null) {
                matches.add(organization);
            }
        }
        return List.copyOf(matches);
    }

    public boolean hasOrganizationNamed(String name) {
        return findByName(name).isPresent();
    }

    public Optional<AllianceRequest> findAllianceRequest(UUID requestId) {
        return Optional.ofNullable(allianceRequests.get(requestId));
    }

    public Optional<AllianceRequest> findAllianceRequestBetween(UUID firstId, UUID secondId) {
        return allianceRequests.values().stream()
                .filter(request ->
                        (request.senderOrganizationId().equals(firstId)
                                && request.targetOrganizationId().equals(secondId))
                                || (request.senderOrganizationId().equals(secondId)
                                && request.targetOrganizationId().equals(firstId))
                )
                .findFirst();
    }

    public Optional<OrganizationAlliance> findAlliance(UUID allianceId) {
        return Optional.ofNullable(alliances.get(allianceId));
    }

    public Optional<OrganizationAlliance> findAllianceBetween(UUID firstId, UUID secondId) {
        return alliances.values().stream()
                .filter(alliance -> alliance.links(firstId, secondId))
                .findFirst();
    }

    public Optional<TerritoryAnchor> findTerritoryAnchor(UUID anchorId) {
        return Optional.ofNullable(territoryAnchors.get(anchorId));
    }

    public List<TerritoryAnchor> findInfluencingTerritoryAnchors(String dimensionId, ChunkPos chunk) {
        return territoryInfluenceIndex.findInfluencingAnchors(dimensionId, chunk);
    }

    public List<TerritoryAnchor> findTerritoryAnchorsIntersecting(
            String dimensionId,
            int minimumChunkX,
            int maximumChunkX,
            int minimumChunkZ,
            int maximumChunkZ
    ) {
        return territoryInfluenceIndex.findIntersectingAnchors(
                dimensionId,
                minimumChunkX,
                maximumChunkX,
                minimumChunkZ,
                maximumChunkZ
        );
    }

    public boolean beginMissionExpirationSweep(UUID organizationId, long sweepWindow) {
        Long previous = missionExpirationSweepWindows.put(organizationId, sweepWindow);
        return previous == null || previous.longValue() != sweepWindow;
    }

    public void addOrganization(Organization organization) {
        organizations.put(organization.id(), organization);
        organizationLookupIndexesDirty = true;
        setDirty();
    }


    public void removeOrganization(UUID organizationId) {
        boolean changed = organizations.remove(organizationId) != null;

        changed |= allianceRequests.values().removeIf(request ->
                request.involves(organizationId)
        );

        changed |= alliances.values().removeIf(alliance ->
                alliance.involves(organizationId)
        );

        boolean territoriesRemoved = territoryAnchors.values().removeIf(anchor ->
                anchor.organizationId().equals(organizationId)
        );
        changed |= territoriesRemoved;

        if (territoriesRemoved) {
            territoryInfluenceIndex.rebuild(territoryAnchors.values());
        }
        missionExpirationSweepWindows.remove(organizationId);
        organizationLookupIndexesDirty = true;

        if (changed) {
            setDirty();
        }
    }

    public void addAllianceRequest(AllianceRequest request) {
        allianceRequests.put(request.id(), request);
        setDirty();
    }

    public boolean removeAllianceRequest(UUID requestId) {
        if (allianceRequests.remove(requestId) == null) {
            return false;
        }

        setDirty();
        return true;
    }

    public void addAlliance(OrganizationAlliance alliance) {
        alliances.put(alliance.id(), alliance);
        setDirty();
    }

    public boolean removeAlliance(UUID allianceId) {
        if (alliances.remove(allianceId) == null) {
            return false;
        }

        setDirty();
        return true;
    }

    public void addTerritoryAnchor(TerritoryAnchor anchor) {
        TerritoryAnchor previous = territoryAnchors.put(anchor.id(), anchor);
        if (previous != null) {
            territoryInfluenceIndex.update(previous, anchor);
        } else {
            territoryInfluenceIndex.add(anchor);
        }
        setDirty();
    }

    public void updateTerritoryAnchor(TerritoryAnchor anchor) {
        TerritoryAnchor previous = territoryAnchors.get(anchor.id());
        if (previous == null) {
            return;
        }

        territoryAnchors.put(anchor.id(), anchor);
        territoryInfluenceIndex.update(previous, anchor);
        setDirty();
    }

    public Optional<TerritoryAnchor> removeTerritoryAnchor(UUID anchorId) {
        TerritoryAnchor removed = territoryAnchors.remove(anchorId);

        if (removed != null) {
            territoryInfluenceIndex.remove(removed);
            setDirty();
        }

        return Optional.ofNullable(removed);
    }

    public void markChanged() {
        setDirty();
    }

    public void markOrganizationLookupChanged() {
        organizationLookupIndexesDirty = true;
        setDirty();
    }

    private void ensureOrganizationLookupIndexes() {
        if (organizationLookupIndexesDirty) {
            rebuildOrganizationLookupIndexes();
        }
    }

    private void rebuildOrganizationLookupIndexes() {
        organizationIdsByMember.clear();
        organizationIdsByLowerName.clear();
        organizationIdsByPendingInvite.clear();

        for (Organization organization : organizations.values()) {
            organizationIdsByLowerName.put(normalizedName(organization.name()), organization.id());

            organization.members().forEach(member ->
                    organizationIdsByMember.put(member.playerId(), organization.id())
            );

            organization.invitations().forEach(invitation ->
                    organizationIdsByPendingInvite
                            .computeIfAbsent(invitation.playerId(), ignored -> new ArrayList<>())
                            .add(organization.id())
            );
        }

        organizationLookupIndexesDirty = false;
    }

    private static String normalizedName(String name) {
        return name == null ? "" : name.strip().toLowerCase(Locale.ROOT);
    }

    private boolean validOrganizationPair(UUID firstId, UUID secondId) {
        return !firstId.equals(secondId)
                && organizations.containsKey(firstId)
                && organizations.containsKey(secondId);
    }

    private List<Organization> organizationsForSaving() {
        return List.copyOf(organizations.values());
    }

    private List<AllianceRequest> allianceRequestsForSaving() {
        return List.copyOf(allianceRequests.values());
    }

    private List<OrganizationAlliance> alliancesForSaving() {
        return List.copyOf(alliances.values());
    }

    private List<TerritoryAnchor> territoryAnchorsForSaving() {
        return List.copyOf(territoryAnchors.values());
    }
}
