package net.zic.guildengine.organization.service;

import net.minecraft.server.MinecraftServer;
import net.zic.guildengine.alliance.AllianceManager;
import net.zic.guildengine.mission.MissionManager;
import net.zic.guildengine.organization.OrganizationManager;
import net.zic.guildengine.territory.TerritoryManager;
import net.zic.guildengine.treasury.TreasuryManager;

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
