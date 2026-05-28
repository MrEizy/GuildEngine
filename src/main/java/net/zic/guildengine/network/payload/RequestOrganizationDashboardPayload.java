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

    public boolean requestsScreenOpen() {
        return initialPanelId != null && !initialPanelId.isBlank();
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
