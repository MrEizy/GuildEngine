package net.zic.guildengine.features.territory;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.zic.guildengine.api.territory.TerritoryApi;
import net.zic.guildengine.api.territory.TerritoryInfluenceContext;
import net.zic.guildengine.api.territory.TerritoryRelationship;
import net.zic.guildengine.config.Config;

import java.util.Optional;

public final class TerritoryProtectionService {

    private TerritoryProtectionService() {
    }

    public static boolean mayInteract(ServerPlayer player, BlockPos position) {
        if (!Config.ENABLE_TRUE_CLAIMING.get()) {
            return true;
        }
        if (!Config.ENABLE_TERRITORY.get()) {
            return true;
        }

        if (player.createCommandSourceStack()
                .permissions()
                .hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            return true;
        }

        ServerLevel level = player.level();
        Optional<TerritoryInfluenceContext> influence = TerritoryApi.findInfluenceAt(player, position);
        if (influence.isEmpty()) {
            return true; // unclaimed
        }

        return influence.get().viewerRelationship() == TerritoryRelationship.MEMBER;
    }
}