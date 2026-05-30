package net.zic.guildengine.network.payload;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.zic.guildengine.GuildEngine;


public record RequestOrganizationDashboardPayload(
        String initialPanelId
) implements CustomPacketPayload {

    public static final RequestOrganizationDashboardPayload INSTANCE =
            new RequestOrganizationDashboardPayload("");

    public static final Type<RequestOrganizationDashboardPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(
                    GuildEngine.MODID,
                    "request_organization_dashboard"
            ));

    public static final StreamCodec<ByteBuf, RequestOrganizationDashboardPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8,
                    RequestOrganizationDashboardPayload::initialPanelId,
                    RequestOrganizationDashboardPayload::new
            );

    public static RequestOrganizationDashboardPayload openPanel(String initialPanelId) {
        return new RequestOrganizationDashboardPayload(
                initialPanelId == null ? "dashboard" : initialPanelId
        );
    }

    public static RequestOrganizationDashboardPayload refreshPanel(String panelId) {
        return new RequestOrganizationDashboardPayload(
                "refresh:" + (panelId == null || panelId.isBlank() ? "dashboard" : panelId)
        );
    }

    public boolean requestsScreenOpen() {
        return initialPanelId != null && !initialPanelId.isBlank() && !initialPanelId.startsWith("refresh:");
    }

    public boolean requestsPanelRefresh() {
        return initialPanelId != null && initialPanelId.startsWith("refresh:");
    }

    public String requestedRefreshPanelId() {
        if (!requestsPanelRefresh()) {
            return "dashboard";
        }
        return initialPanelId.substring("refresh:".length());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
