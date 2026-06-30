package net.zic.guildengine.network.payload.dashboard;

import net.zic.guildengine.config.Config;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.AllianceCandidateView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.AllianceRequestView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.AllianceView;
import net.zic.guildengine.organization.OrganizationPermission;

import java.util.Comparator;

public final class AlliancesPayloadBuilder implements DashboardPayloadBuilder {
    @Override
    public void build(DashboardPayloadContext context, DashboardPayloadDraft draft) {
        if (context.organization().isEmpty()
                || !Config.ENABLE_ALLIANCES.get()
                || !context.includeForPanel(DashboardPanelId.includesAlliances(context.panelId()))) {
            return;
        }

        var organization = context.organization().get();
        var alliances = context.services().alliances();
        var organizations = context.services().organizations();

        draft.alliances = alliances.findAlliancesFor(organization.id()).stream()
                .flatMap(alliance -> {
                    java.util.UUID otherId = alliance.otherOrganizationId(organization.id());
                    return organizations.findOrganizationById(otherId).stream()
                            .map(other -> new AllianceView(
                                    alliance.id().toString(),
                                    other.id().toString(),
                                    other.name(),
                                    other.memberCount()
                            ));
                })
                .sorted(Comparator.comparing(AllianceView::organizationName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        if (!organization.hasPermission(context.player().getUUID(), OrganizationPermission.MANAGE_ALLIANCES)) {
            return;
        }

        draft.incomingAllianceRequests = alliances.findIncomingRequestsFor(organization.id()).stream()
                .flatMap(request -> organizations.findOrganizationById(request.senderOrganizationId()).stream()
                        .map(other -> new AllianceRequestView(
                                request.id().toString(),
                                other.id().toString(),
                                other.name(),
                                other.memberCount()
                        )))
                .sorted(Comparator.comparing(AllianceRequestView::organizationName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        draft.outgoingAllianceRequests = alliances.findOutgoingRequestsFor(organization.id()).stream()
                .flatMap(request -> organizations.findOrganizationById(request.targetOrganizationId()).stream()
                        .map(other -> new AllianceRequestView(
                                request.id().toString(),
                                other.id().toString(),
                                other.name(),
                                other.memberCount()
                        )))
                .sorted(Comparator.comparing(AllianceRequestView::organizationName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        draft.allianceCandidates = alliances.findAllianceCandidates(organization.id()).stream()
                .map(candidate -> new AllianceCandidateView(
                        candidate.id().toString(),
                        candidate.name(),
                        candidate.memberCount()
                ))
                .toList();
    }
}
