package net.zic.guildengine.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.zic.guildengine.network.handler.DashboardActionHandler;
import net.zic.guildengine.network.handler.DashboardRequestHandler;
import net.zic.guildengine.network.handler.GuildMapRequestHandler;
import net.zic.guildengine.network.handler.GuildMapWaypointActionHandler;
import net.zic.guildengine.network.handler.MissionActionHandler;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.GuildMapOverlayPayload;
import net.zic.guildengine.network.payload.GuildMapOverlayRequestPayload;
import net.zic.guildengine.network.payload.GuildMapWaypointActionPayload;
import net.zic.guildengine.network.payload.GuildMapWorldIdentityPayload;
import net.zic.guildengine.network.payload.GuildMapWorldIdentityRequestPayload;
import net.zic.guildengine.network.payload.MissionActionPayload;
import net.zic.guildengine.network.payload.OpenTerritoryFlagDashboardPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.network.payload.RequestOrganizationDashboardPayload;

public final class GuildEngineNetwork {

    private GuildEngineNetwork() {
    }

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("7");

        registrar.playToServer(
                RequestOrganizationDashboardPayload.TYPE,
                RequestOrganizationDashboardPayload.STREAM_CODEC,
                DashboardRequestHandler::handleDashboardRequest
        );

        registrar.playToServer(
                DashboardActionPayload.TYPE,
                DashboardActionPayload.STREAM_CODEC,
                DashboardActionHandler::handleDashboardAction
        );

        registrar.playToServer(
                GuildMapOverlayRequestPayload.TYPE,
                GuildMapOverlayRequestPayload.STREAM_CODEC,
                GuildMapRequestHandler::handle
        );

        registrar.playToServer(
                GuildMapWorldIdentityRequestPayload.TYPE,
                GuildMapWorldIdentityRequestPayload.STREAM_CODEC,
                GuildMapRequestHandler::handleWorldIdentity
        );

        registrar.playToServer(
                GuildMapWaypointActionPayload.TYPE,
                GuildMapWaypointActionPayload.STREAM_CODEC,
                GuildMapWaypointActionHandler::handle
        );

        registrar.playToServer(
                MissionActionPayload.TYPE,
                MissionActionPayload.STREAM_CODEC,
                MissionActionHandler::handleMissionAction
        );

        registrar.playToClient(
                GuildMapWorldIdentityPayload.TYPE,
                GuildMapWorldIdentityPayload.STREAM_CODEC
        );

        registrar.playToClient(
                GuildMapOverlayPayload.TYPE,
                GuildMapOverlayPayload.STREAM_CODEC
        );

        registrar.playToClient(
                OrganizationDashboardPayload.TYPE,
                OrganizationDashboardPayload.STREAM_CODEC
        );

        registrar.playToClient(
                OpenTerritoryFlagDashboardPayload.TYPE,
                OpenTerritoryFlagDashboardPayload.STREAM_CODEC
        );
    }
}
