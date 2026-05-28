package net.zic.guildengine.network.payload;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.zic.guildengine.GuildEngine;


public record OpenTerritoryFlagDashboardPayload(
        String anchorId,
        OrganizationDashboardPayload dashboard
) implements CustomPacketPayload {

    public static final Type<OpenTerritoryFlagDashboardPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(
                    GuildEngine.MODID,
                    "open_territory_flag_dashboard"
            ));

    public static final StreamCodec<ByteBuf, OpenTerritoryFlagDashboardPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8,
                    OpenTerritoryFlagDashboardPayload::anchorId,
                    OrganizationDashboardPayload.STREAM_CODEC,
                    OpenTerritoryFlagDashboardPayload::dashboard,
                    OpenTerritoryFlagDashboardPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
