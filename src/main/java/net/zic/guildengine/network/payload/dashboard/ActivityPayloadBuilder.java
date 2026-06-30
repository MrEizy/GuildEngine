package net.zic.guildengine.network.payload.dashboard;

import net.zic.guildengine.organization.OrganizationPermission;

public final class ActivityPayloadBuilder implements DashboardPayloadBuilder {
    @Override
    public void build(DashboardPayloadContext context, DashboardPayloadDraft draft) {
        if (context.organization().isEmpty()
                || !context.includeForPanel(DashboardPanelId.includesActivity(context.panelId()))) {
            return;
        }

        var organization = context.organization().get();
        if (organization.hasPermission(context.player().getUUID(), OrganizationPermission.VIEW_ACTIVITY_LOG)) {
            draft.activityLog = DashboardPayloadViews.recentActivityLog(organization);
        }
    }
}
