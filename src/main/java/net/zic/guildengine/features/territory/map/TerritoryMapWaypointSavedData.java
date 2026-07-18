package net.zic.guildengine.features.territory.map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.zic.guildengine.GuildEngine;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class TerritoryMapWaypointSavedData extends SavedData {

    private static final Codec<TerritoryMapWaypointSavedData> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    TerritoryMapWaypoint.CODEC.listOf()
                            .optionalFieldOf("waypoints", List.of())
                            .forGetter(TerritoryMapWaypointSavedData::waypointsForSaving)
            ).apply(instance, TerritoryMapWaypointSavedData::new));

    public static final SavedDataType<TerritoryMapWaypointSavedData> TYPE =
            new SavedDataType<>(
                    Identifier.fromNamespaceAndPath(GuildEngine.MODID, "territory_map_waypoints"),
                    TerritoryMapWaypointSavedData::new,
                    CODEC
            );

    private final Map<UUID, TerritoryMapWaypoint> waypoints = new LinkedHashMap<>();

    public TerritoryMapWaypointSavedData() {
    }

    private TerritoryMapWaypointSavedData(List<TerritoryMapWaypoint> savedWaypoints) {
        for (TerritoryMapWaypoint waypoint : savedWaypoints) {
            waypoints.put(waypoint.id(), waypoint);
        }
    }

    public static TerritoryMapWaypointSavedData get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public Collection<TerritoryMapWaypoint> waypoints() {
        return List.copyOf(waypoints.values());
    }

    public Optional<TerritoryMapWaypoint> find(UUID waypointId) {
        return Optional.ofNullable(waypoints.get(waypointId));
    }

    public void put(TerritoryMapWaypoint waypoint) {
        waypoints.put(waypoint.id(), waypoint);
        setDirty();
    }

    public Optional<TerritoryMapWaypoint> remove(UUID waypointId) {
        TerritoryMapWaypoint removed = waypoints.remove(waypointId);
        if (removed != null) {
            setDirty();
        }
        return Optional.ofNullable(removed);
    }

    private List<TerritoryMapWaypoint> waypointsForSaving() {
        return List.copyOf(waypoints.values());
    }
}
