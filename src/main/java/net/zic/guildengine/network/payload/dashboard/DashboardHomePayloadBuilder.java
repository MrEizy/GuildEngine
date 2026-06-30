package net.zic.guildengine.network.payload.dashboard;

import net.zic.guildengine.network.payload.OrganizationDashboardPayload.ReceivedInvitationView;

public final class DashboardHomePayloadBuilder implements DashboardPayloadBuilder {
    @Override
    public void build(DashboardPayloadContext context, DashboardPayloadDraft draft) {
        if (!context.includeForPanel(DashboardPanelId.includesInvitations(context.panelId()))) {
            return;
        }

        draft.receivedInvitations = context.services().organizations()
                .findPendingInvitations(context.player().getUUID())
                .stream()
                .map(organization -> new ReceivedInvitationView(
                        organization.id().toString(),
                        organization.name()
                ))
                .toList();
    }
}
