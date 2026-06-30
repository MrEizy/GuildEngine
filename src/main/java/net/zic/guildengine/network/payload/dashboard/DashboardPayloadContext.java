package net.zic.guildengine.network.payload.dashboard;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.service.OrganizationServices;

import java.util.Optional;

public record DashboardPayloadContext(
        DashboardPayloadRequest request,
        MinecraftServer server,
        ServerPlayer player,
        OrganizationServices services,
        Optional<Organization> organization
) {
    public String panelId() {
        return request.panelId();
    }

    public boolean panelSpecific() {
        return request.panelSpecific();
    }

    public boolean includeForPanel(boolean panelIncludesData) {
        return !panelSpecific() || panelIncludesData;
    }
}
