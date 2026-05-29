package net.zic.guildengine.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.zic.guildengine.network.handler.DashboardActionHandler;
import net.zic.guildengine.network.handler.DashboardRequestHandler;
import net.zic.guildengine.network.handler.MissionActionHandler;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.MissionActionPayload;
import net.zic.guildengine.network.payload.OpenTerritoryFlagDashboardPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.network.payload.RequestOrganizationDashboardPayload;
import net.zic.guildengine.network.payload.TerritoryMapRequestPayload;

/**
 * Registers Guild Engine's network payloads.
 *
 * <p>Server-side payload behaviour lives in focused handlers instead of this
 * registrar so networking setup remains readable as features grow.</p>
 */
public final class GuildEngineNetwork {

    private GuildEngineNetwork() {
    }

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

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
                TerritoryMapRequestPayload.TYPE,
                TerritoryMapRequestPayload.STREAM_CODEC,
                DashboardRequestHandler::handleTerritoryMapRequest
        );

        registrar.playToServer(
                MissionActionPayload.TYPE,
                MissionActionPayload.STREAM_CODEC,
                MissionActionHandler::handleMissionAction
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
