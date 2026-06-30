package net.zic.guildengine.network.payload.dashboard;

import net.zic.guildengine.features.mission.MissionManager;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.MemberView;
import net.zic.guildengine.organization.OrganizationMember;
import net.zic.guildengine.organization.OrganizationRoleHierarchy;

import java.util.Comparator;

public final class MembersPayloadBuilder implements DashboardPayloadBuilder {
    @Override
    public void build(DashboardPayloadContext context, DashboardPayloadDraft draft) {
        if (context.organization().isEmpty()
                || !context.includeForPanel(DashboardPanelId.includesMembers(context.panelId()))) {
            return;
        }

        var organization = context.organization().get();
        draft.members = organization.members().stream()
                .sorted(Comparator
                        .<OrganizationMember>comparingInt(member ->
                                OrganizationRoleHierarchy.authority(
                                        organization.getMemberRole(member.playerId())
                                )
                        )
                        .reversed()
                        .thenComparing(member -> DashboardPayloadViews.resolvePlayerName(context.server(), member), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(member -> member.playerId().toString()))
                .map(member -> new MemberView(
                        member.playerId().toString(),
                        DashboardPayloadViews.resolvePlayerName(context.server(), member),
                        member.roleId(),
                        organization.isOwner(member.playerId()),
                        MissionManager.canAssignTo(
                                organization,
                                context.player().getUUID(),
                                member.playerId()
                        )
                ))
                .toList();
    }
}
