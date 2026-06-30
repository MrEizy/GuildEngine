package net.zic.guildengine.network.payload.dashboard;

public interface DashboardPayloadBuilder {
    void build(DashboardPayloadContext context, DashboardPayloadDraft draft);
}
