package net.zic.guildengine.network.payload.dashboard;

import net.zic.guildengine.network.payload.OrganizationDashboardPayload.OpenOrganizationView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.OutgoingInvitationView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.RecruitablePlayerView;
import net.zic.guildengine.organization.OrganizationPermission;

public final class RecruitmentPayloadBuilder implements DashboardPayloadBuilder {
    @Override
    public void build(DashboardPayloadContext context, DashboardPayloadDraft draft) {
        if (!context.includeForPanel(DashboardPanelId.includesRecruitment(context.panelId()))) {
            return;
        }

        var organizations = context.services().organizations();

        if (context.organization().isEmpty()) {
            draft.openOrganizations = organizations.findOpenOrganizations(context.player().getUUID()).stream()
                    .map(organization -> new OpenOrganizationView(
                            organization.id().toString(),
                            organization.name(),
                            organization.memberCount(),
                            organizations.maximumMembersFor(organization)
                    ))
                    .toList();
            return;
        }

        var organization = context.organization().get();
        if (!organization.hasPermission(context.player().getUUID(), OrganizationPermission.INVITE_MEMBERS)) {
            return;
        }

        draft.outgoingInvitations = organization.invitations().stream()
                .map(invitation -> new OutgoingInvitationView(
                        invitation.playerId().toString(),
                        DashboardPayloadViews.resolveInvitationName(context.server(), invitation)
                ))
                .toList();

        draft.recruitablePlayers = context.server().getPlayerList().getPlayers().stream()
                .filter(other -> !other.getUUID().equals(context.player().getUUID()))
                .filter(other -> organizations.findOrganizationForPlayer(other.getUUID()).isEmpty())
                .filter(other -> !organization.hasPendingInvite(other.getUUID()))
                .map(other -> new RecruitablePlayerView(
                        other.getUUID().toString(),
                        other.getName().getString()
                ))
                .toList();
    }
}
