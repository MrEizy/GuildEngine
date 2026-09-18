package net.zic.guildengine.network.handler;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.features.territory.map.TerritoryMapDimensionAccess;
import net.zic.guildengine.features.territory.map.TerritoryMapWaypointManager;
import net.zic.guildengine.network.payload.GuildMapWaypointActionPayload;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.service.organization.OrganizationServices;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class GuildMapWaypointActionHandler {

    private GuildMapWaypointActionHandler() {
    }

    public static void handle(GuildMapWaypointActionPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)
                || !Config.ENABLE_TERRITORY.get()
                || !DashboardRequestLimiter.allow(player, DashboardRequestLimiter.RequestKind.TERRITORY_WAYPOINT)) {
            return;
        }

        TerritoryMapWaypointManager manager = TerritoryMapWaypointManager.get(player.level().getServer());
        if (GuildMapWaypointActionPayload.CREATE.equals(payload.action())) {
            create(player, manager, payload);
        } else if (GuildMapWaypointActionPayload.DELETE.equals(payload.action())) {
            delete(player, manager, payload.waypointId());
        }
    }

    private static void create(
            ServerPlayer player,
            TerritoryMapWaypointManager manager,
            GuildMapWaypointActionPayload payload
    ) {
        OrganizationServices services = OrganizationServices.forServer(player.level().getServer());
        Optional<Organization> viewerOrganization = services.organizations().findOrganizationForPlayer(player.getUUID());
        List<String> dimensions = TerritoryMapDimensionAccess.availableDimensions(player, services.territory(), viewerOrganization);
        if (!dimensions.contains(payload.dimensionId())) {
            return;
        }

        ServerLevel level = TerritoryMapDimensionAccess.resolve(player, payload.dimensionId(), dimensions);
        TerritoryMapWaypointManager.CreateStatus status = manager.create(
                player,
                level,
                new BlockPos(payload.x(), payload.y(), payload.z())
        );
        switch (status) {
            case SUCCESS -> player.sendSystemMessage(Component.translatable("message.guildengine.territory.waypoint.created"));
            case LIMIT_REACHED -> player.sendSystemMessage(Component.translatable(
                    "message.guildengine.territory.waypoint.limit",
                    TerritoryMapWaypointManager.MAX_WAYPOINTS_PER_PLAYER
            ));
            case ALREADY_EXISTS -> player.sendSystemMessage(Component.translatable(
                    "message.guildengine.territory.waypoint.already_exists"
            ));
        }
    }

    private static void delete(ServerPlayer player, TerritoryMapWaypointManager manager, String waypointId) {
        UUID id;
        try {
            id = UUID.fromString(waypointId);
        } catch (IllegalArgumentException exception) {
            player.sendSystemMessage(Component.translatable("message.guildengine.territory.waypoint.not_found"));
            return;
        }

        switch (manager.remove(player, id)) {
            case SUCCESS -> player.sendSystemMessage(Component.translatable("message.guildengine.territory.waypoint.deleted"));
            case NOT_FOUND -> player.sendSystemMessage(Component.translatable("message.guildengine.territory.waypoint.not_found"));
            case NOT_OWNED -> player.sendSystemMessage(Component.translatable("message.guildengine.territory.waypoint.not_owned"));
        }
    }
}
