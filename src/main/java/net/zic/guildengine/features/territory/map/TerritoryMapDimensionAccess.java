package net.zic.guildengine.features.territory.map;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.zic.guildengine.features.territory.TerritoryManager;
import net.zic.guildengine.organization.Organization;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class TerritoryMapDimensionAccess {

    private TerritoryMapDimensionAccess() {
    }

    public static List<String> availableDimensions(
            ServerPlayer player,
            TerritoryManager territoryManager,
            Optional<Organization> organization
    ) {
        Set<String> candidates = new LinkedHashSet<>();
        candidates.add(TerritoryManager.dimensionId(player.level()));
        candidates.addAll(TerritoryMapExplorationManager.get(player.level().getServer()).exploredDimensions(player));
        organization.ifPresent(value -> territoryManager.anchorsFor(value.id()).stream()
                .map(anchor -> anchor.dimensionId())
                .forEach(candidates::add));

        Set<String> existing = new LinkedHashSet<>();
        for (ServerLevel level : player.level().getServer().getAllLevels()) {
            existing.add(TerritoryManager.dimensionId(level));
        }
        candidates.retainAll(existing);
        return List.copyOf(candidates);
    }

    public static ServerLevel resolve(
            ServerPlayer player,
            String requestedDimensionId,
            List<String> availableDimensions
    ) {
        String acceptedDimensionId = availableDimensions.contains(requestedDimensionId)
                ? requestedDimensionId
                : TerritoryManager.dimensionId(player.level());
        MinecraftServer server = player.level().getServer();
        for (ServerLevel level : server.getAllLevels()) {
            if (TerritoryManager.dimensionId(level).equals(acceptedDimensionId)) {
                return level;
            }
        }
        return (ServerLevel) player.level();
    }
}
