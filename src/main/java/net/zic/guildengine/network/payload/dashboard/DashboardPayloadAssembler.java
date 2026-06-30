package net.zic.guildengine.network.payload.dashboard;

import net.minecraft.server.MinecraftServer;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.OrganizationMember;
import net.zic.guildengine.organization.RecruitmentMode;
import net.zic.guildengine.service.organization.OrganizationPermissionService;
import net.zic.guildengine.service.organization.OrganizationServices;
import net.zic.guildengine.organization.tier.OrganizationTierCatalog;
import net.zic.guildengine.organization.tier.OrganizationTierDefinition;
import net.zic.guildengine.util.GuildEngineProfiler;

import java.util.List;

public final class DashboardPayloadAssembler {

    private static final List<DashboardPayloadBuilder> BUILDERS = List.of(
            new DashboardHomePayloadBuilder(),
            new MembersPayloadBuilder(),
            new RecruitmentPayloadBuilder(),
            new RolesPayloadBuilder(),
            new ChatPayloadBuilder(),
            new ActivityPayloadBuilder(),
            new TreasuryPayloadBuilder(),
            new MissionsPayloadBuilder(),
            new AlliancesPayloadBuilder(),
            new TerritoryPayloadBuilder()
    );

    private DashboardPayloadAssembler() {
    }

    public static OrganizationDashboardPayload create(DashboardPayloadRequest request) {
        return GuildEngineProfiler.measure(
                "dashboard_payload."
                        + (request.openScreen() ? "open." : "sync.")
                        + (request.panelId().isBlank() ? "all" : request.panelId()),
                () -> createUnprofiled(request)
        );
    }

    private static OrganizationDashboardPayload createUnprofiled(DashboardPayloadRequest request) {
        MinecraftServer server = request.player().level().getServer();
        OrganizationServices services = OrganizationServices.forServer(server);

        services.organizations().refreshKnownName(
                request.player().getUUID(),
                request.player().getName().getString()
        );

        var organization = services.organizations().findOrganizationForPlayer(request.player().getUUID());
        DashboardPayloadContext context = new DashboardPayloadContext(
                request,
                server,
                request.player(),
                services,
                organization
        );
        DashboardPayloadDraft draft = new DashboardPayloadDraft(request);

        draft.organizationTierCount = OrganizationTierCatalog.tiers().size();

        organization.ifPresent(resolved -> {
            draft.organizationName = resolved.name();
            draft.leaderTitle = resolved.settings().leaderTitleOrDefault(Config.LEADER_TITLE.get());
            draft.motto = resolved.settings().motto();
            draft.emblem = resolved.emblem();
            draft.memberCount = resolved.memberCount();
            draft.maximumMembers = services.organizations().maximumMembersFor(resolved);
            draft.friendlyFire = resolved.settings().friendlyFire();
            draft.recruitmentModeId = resolved.settings().recruitmentMode().id();
            draft.maximumTerritoryFlags = services.territory().maximumStandardsFor(resolved);

            OrganizationMember viewer = resolved.getMember(request.player().getUUID());
            if (viewer != null) {
                draft.viewerRoleId = viewer.roleId();
            }

            draft.viewerPermissionFlags = OrganizationPermissionService.memberPermissionFlags(
                    resolved,
                    request.player().getUUID()
            );

            OrganizationTierDefinition currentTier = OrganizationTierCatalog.current(resolved);
            draft.organizationTier = DashboardPayloadViews.tierView(currentTier);
            var nextTier = OrganizationTierCatalog.next(resolved);
            draft.hasNextOrganizationTier = nextTier.isPresent();
            draft.nextOrganizationTier = nextTier
                    .map(DashboardPayloadViews::tierView)
                    .orElse(OrganizationDashboardPayload.TierView.empty());
        });

        if (organization.isEmpty()) {
            draft.recruitmentModeId = RecruitmentMode.INVITE_ONLY.id();
        }

        for (DashboardPayloadBuilder builder : BUILDERS) {
            builder.build(context, draft);
        }

        return draft.toPayload(context);
    }
}
