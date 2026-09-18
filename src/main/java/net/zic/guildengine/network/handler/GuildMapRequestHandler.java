package net.zic.guildengine.network.handler;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.zic.guildengine.data.GuildMapWorldIdentitySavedData;
import net.zic.guildengine.network.payload.GuildMapOverlayRequestPayload;
import net.zic.guildengine.network.payload.GuildMapOverlaySnapshotFactory;
import net.zic.guildengine.network.payload.GuildMapWorldIdentityPayload;
import net.zic.guildengine.network.payload.GuildMapWorldIdentityRequestPayload;

public final class GuildMapRequestHandler {

    private GuildMapRequestHandler() {
    }

    public static void handle(GuildMapOverlayRequestPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (!DashboardRequestLimiter.allow(player, DashboardRequestLimiter.RequestKind.TERRITORY_MAP)) {
            return;
        }

        PacketDistributor.sendToPlayer(player, GuildMapOverlaySnapshotFactory.create(player, payload));
    }

    public static void handleWorldIdentity(GuildMapWorldIdentityRequestPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }

        String worldId = GuildMapWorldIdentitySavedData
                .get(player.level().getServer())
                .worldId()
                .toString();
        PacketDistributor.sendToPlayer(player, new GuildMapWorldIdentityPayload(worldId));
    }
}
