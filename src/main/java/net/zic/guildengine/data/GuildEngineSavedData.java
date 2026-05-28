package net.zic.guildengine.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.zic.guildengine.GuildEngine;
import net.zic.guildengine.alliance.AllianceRequest;
import net.zic.guildengine.alliance.OrganizationAlliance;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.territory.TerritoryAnchor;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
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

    public GuildEngineSavedData() {
        this.organizations = new LinkedHashMap<>();
        this.allianceRequests = new LinkedHashMap<>();
        this.alliances = new LinkedHashMap<>();
        this.territoryAnchors = new LinkedHashMap<>();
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
    }

    public static GuildEngineSavedData get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public Collection<Organization> organizations() {
        return Collections.unmodifiableCollection(organizations.values());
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
        return organizations.values().stream()
                .filter(organization -> organization.name().equalsIgnoreCase(name))
                .findFirst();
    }

    public Optional<Organization> findByMember(UUID playerId) {
        return organizations.values().stream()
                .filter(organization -> organization.containsMember(playerId))
                .findFirst();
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

    public void addOrganization(Organization organization) {
        organizations.put(organization.id(), organization);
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

        changed |= territoryAnchors.values().removeIf(anchor ->
                anchor.organizationId().equals(organizationId)
        );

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
        territoryAnchors.put(anchor.id(), anchor);
        setDirty();
    }

    public void updateTerritoryAnchor(TerritoryAnchor anchor) {
        if (!territoryAnchors.containsKey(anchor.id())) {
            return;
        }

        territoryAnchors.put(anchor.id(), anchor);
        setDirty();
    }

    public Optional<TerritoryAnchor> removeTerritoryAnchor(UUID anchorId) {
        TerritoryAnchor removed = territoryAnchors.remove(anchorId);

        if (removed != null) {
            setDirty();
        }

        return Optional.ofNullable(removed);
    }

    public void markChanged() {
        setDirty();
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
