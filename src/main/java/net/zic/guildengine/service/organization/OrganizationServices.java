package net.zic.guildengine.service.organization;

import net.minecraft.server.MinecraftServer;
import net.zic.guildengine.features.alliance.AllianceManager;
import net.zic.guildengine.features.mission.MissionManager;
import net.zic.guildengine.organization.OrganizationManager;
import net.zic.guildengine.features.territory.TerritoryManager;
import net.zic.guildengine.features.treasury.TreasuryManager;

public record OrganizationServices(
        OrganizationManager organizations,
        AllianceManager alliances,
        TerritoryManager territory,
        MissionManager missions,
        TreasuryManager treasury
) {
    public static OrganizationServices forServer(MinecraftServer server) {
        return new OrganizationServices(
                OrganizationManager.get(server),
                AllianceManager.get(server),
                TerritoryManager.get(server),
                MissionManager.get(server),
                TreasuryManager.get(server)
        );
    }
}
