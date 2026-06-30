package net.zic.guildengine.network.payload;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.zic.guildengine.Config;
import net.zic.guildengine.alliance.AllianceManager;
import net.zic.guildengine.api.territory.TerritoryApi;
import net.zic.guildengine.api.territory.TerritoryInfluenceContext;
import net.zic.guildengine.api.territory.TerritoryMapTerrainSample;
import net.zic.guildengine.activity.OrganizationActivityLogEntry;
import net.zic.guildengine.chat.OrganizationChatMessage;
import net.zic.guildengine.chat.OrganizationChatService;
import net.zic.guildengine.emblem.OrganizationEmblem;
import net.zic.guildengine.mission.MissionAssignmentMode;
import net.zic.guildengine.mission.MissionManager;
import net.zic.guildengine.mission.MissionObjective;
import net.zic.guildengine.mission.MissionObjectiveType;
import net.zic.guildengine.mission.MissionStatus;
import net.zic.guildengine.mission.OrganizationMission;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationInvitation;
import net.zic.guildengine.organization.OrganizationManager;
import net.zic.guildengine.organization.OrganizationMember;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.OrganizationRole;
import net.zic.guildengine.organization.OrganizationRoleHierarchy;
import net.zic.guildengine.organization.RecruitmentMode;
import net.zic.guildengine.organization.tier.OrganizationTierCatalog;
import net.zic.guildengine.organization.tier.OrganizationTierDefinition;
import net.zic.guildengine.territory.TerritoryManager;
import net.zic.guildengine.treasury.TreasuryCategoryCatalog;
import net.zic.guildengine.treasury.TreasuryCategoryDefinition;
import net.zic.guildengine.treasury.TreasuryManager;
import net.zic.guildengine.util.GuildEngineProfiler;
import net.zic.guildengine.util.PlayerInventorySlots;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.zic.guildengine.network.payload.OrganizationDashboardPayload.AllianceCandidateView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.AllianceRequestView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.AllianceView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.ActivityLogView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.ChatMessageView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.EmblemView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.MemberView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.MissionView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.OpenOrganizationView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.OutgoingInvitationView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.ReceivedInvitationView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.RecruitablePlayerView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.RoleView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TerritoryAnchorView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TerritoryInfluenceView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TerritoryMapChunkView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TreasuryCategoryView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TreasuryStackView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TierView;

import static net.zic.guildengine.network.payload.OrganizationDashboardPayload.*;

public final class OrganizationDashboardSnapshotFactory {

    private OrganizationDashboardSnapshotFactory() {
    }

    public static OrganizationDashboardPayload openFor(ServerPlayer player) {
        return openFor(player, "dashboard");
    }

    public static OrganizationDashboardPayload openFor(
            ServerPlayer player,
            String initialPanelId
    ) {
        String panelId = normalizePanelId(initialPanelId);
        return createFor(
                player,
                true,
                panelId,
                player.blockPosition().getX() >> 4,
                player.blockPosition().getZ() >> 4,
                DEFAULT_TERRITORY_MAP_RADIUS,
                panelId.equals("territory"),
                true
        );
    }

    public static OrganizationDashboardPayload syncFor(ServerPlayer player) {
        return createFor(
                player,
                false,
                "",
                player.blockPosition().getX() >> 4,
                player.blockPosition().getZ() >> 4,
                DEFAULT_TERRITORY_MAP_RADIUS,
                false
        );
    }

    public static OrganizationDashboardPayload syncForPanel(ServerPlayer player, String panelId) {
        String normalizedPanelId = normalizePanelId(panelId);
        return createFor(
                player,
                false,
                normalizedPanelId,
                player.blockPosition().getX() >> 4,
                player.blockPosition().getZ() >> 4,
                DEFAULT_TERRITORY_MAP_RADIUS,
                normalizedPanelId.equals("territory"),
                true
        );
    }

    public static OrganizationDashboardPayload syncForTerritoryMap(
            ServerPlayer player,
            int centerChunkX,
            int centerChunkZ,
            int radius
    ) {
        return createFor(
                player,
                false,
                "territory",
                centerChunkX,
                centerChunkZ,
                clampTerritoryMapRadius(radius),
                true,
                true
        );
    }

    public static OrganizationDashboardPayload createFor(ServerPlayer player) {
        return openFor(player);
    }

    private static OrganizationDashboardPayload createFor(
            ServerPlayer player,
            boolean openScreen,
            String initialPanelId,
            int requestedMapCenterChunkX,
            int requestedMapCenterChunkZ,
            int requestedMapRadius,
            boolean includeTerritoryMap
    ) {
        return createFor(
                player,
                openScreen,
                initialPanelId,
                requestedMapCenterChunkX,
                requestedMapCenterChunkZ,
                requestedMapRadius,
                includeTerritoryMap,
                false
        );
    }

    private static OrganizationDashboardPayload createFor(
            ServerPlayer player,
            boolean openScreen,
            String initialPanelId,
            int requestedMapCenterChunkX,
            int requestedMapCenterChunkZ,
            int requestedMapRadius,
            boolean includeTerritoryMap,
            boolean panelSpecific
    ) {
        String panelId = normalizePanelId(initialPanelId);
        return GuildEngineProfiler.measure(
                "dashboard_payload." + (openScreen ? "open." : "sync.") + panelId,
                () -> createForUnprofiled(
                        player,
                        openScreen,
                        panelId,
                        requestedMapCenterChunkX,
                        requestedMapCenterChunkZ,
                        requestedMapRadius,
                        includeTerritoryMap,
                        panelSpecific
                )
        );
    }

    private static OrganizationDashboardPayload createForUnprofiled(
            ServerPlayer player,
            boolean openScreen,
            String initialPanelId,
            int requestedMapCenterChunkX,
            int requestedMapCenterChunkZ,
            int requestedMapRadius,
            boolean includeTerritoryMap,
            boolean panelSpecific
    ) {
        MinecraftServer server = player.level().getServer();
        OrganizationManager manager = OrganizationManager.get(server);
        AllianceManager allianceManager = AllianceManager.get(server);
        TerritoryManager territoryManager = TerritoryManager.get(server);
        MissionManager missionManager = MissionManager.get(server);
        TreasuryManager treasuryManager = TreasuryManager.get(server);

        manager.refreshKnownName(
                player.getUUID(),
                player.getName().getString()
        );

        Optional<Organization> result =
                manager.findOrganizationForPlayer(player.getUUID());

        String organizationName = "";
        String leaderTitle = Config.LEADER_TITLE.get();
        String motto = "";
        OrganizationEmblem emblem = OrganizationEmblem.defaultEmblem();
        String viewerRoleId = "";
        int memberCount = 0;
        int maximumMembers = Config.MAX_MEMBERS.get();
        int viewerPermissionFlags = 0;
        boolean friendlyFire = Config.DEFAULT_FRIENDLY_FIRE.get();
        String recruitmentModeId = RecruitmentMode.INVITE_ONLY.id();
        TierView organizationTier = TierView.empty();
        boolean hasNextOrganizationTier = false;
        TierView nextOrganizationTier = TierView.empty();
        int organizationTierCount = OrganizationTierCatalog.tiers().size();
        int maximumTerritoryFlags = Config.MAX_FLAGS_PER_ORGANIZATION.get();

        List<MemberView> members = List.of();
        List<OpenOrganizationView> openOrganizations = List.of();
        List<OutgoingInvitationView> outgoingInvitations = List.of();
        List<RecruitablePlayerView> recruitablePlayers = List.of();
        List<RoleView> roles = List.of();
        List<ChatMessageView> chatMessages = List.of();
        List<ActivityLogView> activityLog = List.of();
        int treasuryCapacity = 0;
        boolean viewerCanViewTreasury = false;
        boolean viewerCanDepositTreasury = false;
        boolean viewerCanWithdrawTreasury = false;
        List<TreasuryCategoryView> treasuryCategories = createTreasuryCategoryViews();
        List<TreasuryStackView> treasuryStacks = List.of();
        int inventoryCapacity = PlayerInventorySlots.MAIN_INVENTORY_SIZE;
        List<TreasuryStackView> inventoryStacks = List.of();
        List<MissionView> missions = List.of();
        List<AllianceView> alliances = List.of();
        List<AllianceRequestView> incomingAllianceRequests = List.of();
        List<AllianceRequestView> outgoingAllianceRequests = List.of();
        List<AllianceCandidateView> allianceCandidates = List.of();
        List<TerritoryAnchorView> territoryAnchors = List.of();
        boolean hasCurrentTerritoryInfluence = false;
        TerritoryInfluenceView currentTerritoryInfluence = TerritoryInfluenceView.empty();
        String territoryMapDimensionId = TerritoryManager.dimensionId(player.level());
        int territoryMapCenterChunkX = requestedMapCenterChunkX;
        int territoryMapCenterChunkZ = requestedMapCenterChunkZ;
        int territoryMapRadius = clampTerritoryMapRadius(requestedMapRadius);
        List<TerritoryMapChunkView> territoryMapChunks = List.of();

        String panelId = normalizePanelId(initialPanelId);
        boolean includeMembers = !panelSpecific || panelId.equals("members") || panelId.equals("create_mission");
        boolean includeInvitations = !panelSpecific || panelId.equals("dashboard") || panelId.equals("invitations");
        boolean includeRecruitment = !panelSpecific || panelId.equals("recruit");
        boolean includeRoles = !panelSpecific || panelId.equals("roles") || panelId.equals("create_mission");
        boolean includeChat = !panelSpecific || panelId.equals("chat");
        boolean includeActivity = !panelSpecific || panelId.equals("activity");
        boolean includeTreasury = !panelSpecific || panelId.equals("treasury") || panelId.equals("create_mission");
        boolean includeMissions = !panelSpecific || panelId.equals("missions") || panelId.equals("create_mission");
        boolean includeAlliances = !panelSpecific || panelId.equals("alliances");
        boolean includeTerritory = !panelSpecific || panelId.equals("territory");
        boolean includeInfluence = result.isPresent() && (!panelSpecific || panelId.equals("territory"));
        if (panelSpecific && !panelId.equals("territory")) {
            includeTerritoryMap = false;
        }

        if (result.isPresent()) {
            Organization organization = result.get();

            organizationName = organization.name();
            leaderTitle = organization.settings().leaderTitleOrDefault(Config.LEADER_TITLE.get());
            motto = organization.settings().motto();
            emblem = organization.emblem();
            memberCount = organization.memberCount();
            maximumMembers = manager.maximumMembersFor(organization);
            friendlyFire = organization.settings().friendlyFire();
            recruitmentModeId = organization.settings().recruitmentMode().id();
            OrganizationTierDefinition currentTier = OrganizationTierCatalog.current(organization);
            organizationTier = tierView(currentTier);
            Optional<OrganizationTierDefinition> nextTier = OrganizationTierCatalog.next(organization);
            hasNextOrganizationTier = nextTier.isPresent();
            nextOrganizationTier = nextTier
                    .map(OrganizationDashboardSnapshotFactory::tierView)
                    .orElse(TierView.empty());
            maximumTerritoryFlags = territoryManager.maximumStandardsFor(organization);

            OrganizationMember viewer = organization.getMember(player.getUUID());

            if (viewer != null) {
                viewerRoleId = viewer.roleId();
            }

            viewerPermissionFlags = permissionsForMember(organization, player);

            if (includeMembers) {
                members = organization.members().stream()
                    .sorted(Comparator
                            .<OrganizationMember>comparingInt(member ->
                                    OrganizationRoleHierarchy.authority(
                                            organization.getMemberRole(member.playerId())
                                    )
                            )
                            .reversed()
                            .thenComparing(member -> resolvePlayerName(server, member), String.CASE_INSENSITIVE_ORDER)
                            .thenComparing(member -> member.playerId().toString()))
                    .map(member -> new MemberView(
                            member.playerId().toString(),
                            resolvePlayerName(server, member),
                            member.roleId(),
                            organization.isOwner(member.playerId()),
                            MissionManager.canAssignTo(
                                    organization,
                                    player.getUUID(),
                                    member.playerId()
                            )
                    ))
                    .toList();
            }

            if (includeRoles) {
                roles = organization.roles().stream()
                    .sorted(OrganizationRoleHierarchy.displayOrder())
                    .map(role -> new RoleView(
                            role.id(),
                            role.displayName(),
                            OrganizationRoleHierarchy.authority(role),
                            permissionsForRole(role)
                    ))
                    .toList();
            }

            if (includeChat && Config.ENABLE_CHAT.get()) {
                chatMessages = OrganizationChatService.get(server)
                        .history(organization.id())
                        .stream()
                        .map(message -> new ChatMessageView(
                                message.id().toString(),
                                message.senderId().toString(),
                                message.senderName(),
                                message.senderRoleId(),
                                resolveChatRoleName(organization, message),
                                message.message(),
                                message.sentAtMillis(),
                                message.pinned()
                        ))
                        .toList();
            }

            if (includeActivity && organization.hasPermission(player.getUUID(), OrganizationPermission.VIEW_ACTIVITY_LOG)) {
                activityLog = recentActivityLog(organization);
            }

            if (includeTreasury && Config.ENABLE_TREASURY.get()) {
                treasuryCapacity = treasuryManager.capacityFor(organization);
                viewerCanViewTreasury = treasuryManager.canView(organization, player.getUUID());
                viewerCanDepositTreasury = treasuryManager.canDeposit(organization, player.getUUID());
                viewerCanWithdrawTreasury = treasuryManager.canWithdraw(organization, player.getUUID());
                if (viewerCanViewTreasury) {
                    treasuryStacks = organization.treasury().occupiedSlots(treasuryCapacity).stream()
                            .map(slot -> TreasuryStackView.from(
                                    slot.slot(),
                                    slot.stack(),
                                    TreasuryCategoryCatalog.categoryIdFor(slot.stack())
                            ))
                            .toList();
                }
                if (viewerCanDepositTreasury
                        || organization.hasPermission(player.getUUID(), OrganizationPermission.ASSIGN_MISSIONS)) {
                    inventoryStacks = createInventoryStackViews(player);
                }
            }

            if (includeMissions && Config.ENABLE_MISSIONS.get()) {
                missionManager.expireOrganizationMissionsOncePerSweep(organization);
                long now = System.currentTimeMillis();
                missions = organization.missions().stream()
                        .filter(mission -> mission.status() != MissionStatus.CANCELLED)
                        .sorted(
                                Comparator.comparingInt(
                                                (OrganizationMission mission) -> mission.status().sortOrder()
                                        )
                                        .thenComparing(
                                                Comparator.comparingLong(OrganizationMission::createdAt).reversed()
                                        )
                        )
                        .limit(64)
                        .map(mission -> {
                            MissionObjective displayedObjective = mission.objectiveFor(player.getUUID());
                            return new MissionView(
                                    mission.id().toString(),
                                    mission.title(),
                                    mission.description(),
                                    mission.rewardText(),
                                    mission.hasItemReward() ? mission.itemReward().getHoverName().getString() : "",
                                    mission.itemRewardCount(),
                                    mission.unclaimedItemRewardCount(),
                                    mission.assignmentMode().id(),
                                    mission.targetRoleId(),
                                    resolveMissionRoleName(organization, mission.targetRoleId()),
                                    mission.participantCount(),
                                    mission.assignedMemberId() == null
                                            ? ""
                                            : resolveMissionMemberName(server, organization, mission.assignedMemberId()),
                                    resolveMissionMemberName(server, organization, mission.assignedById()),
                                    mission.status().id(),
                                    displayedObjective.type().id(),
                                    objectiveDetail(displayedObjective),
                                    displayedObjective.progress(),
                                    displayedObjective.requiredAmount(),
                                    mission.objectiveComplete(player.getUUID()),
                                    mission.automaticCompletion(),
                                    mission.expiresAt(),
                                    mission.deadlineDurationMillis() / 1000L,
                                    mission.hasDeadline() ? Math.max(0L, mission.remainingMillis(now) / 1000L) : 0L,
                                    mission.isAssignedTo(player.getUUID()),
                                    MissionManager.canReview(organization, player.getUUID(), mission),
                                    MissionManager.canCancel(organization, player.getUUID(), mission),
                                    MissionManager.canClaimOpenMission(organization, player.getUUID(), mission),
                                    mission.isAssignedTo(player.getUUID())
                                            && mission.status() == MissionStatus.COMPLETED
                                            && mission.hasUnclaimedItemReward(),
                                    MissionManager.canReclaimExpiredReward(organization, player.getUUID(), mission),
                                    (mission.assignmentMode() == MissionAssignmentMode.OPEN
                                            || mission.assignmentMode() == MissionAssignmentMode.COMPETITIVE)
                                            && mission.isAssignedTo(player.getUUID())
                                            && mission.status() == MissionStatus.ASSIGNED
                                            && !(displayedObjective.type() == MissionObjectiveType.DELIVER_ITEM
                                                    && displayedObjective.progress() > 0)
                            );
                        })
                        .toList();
            }

            if (includeAlliances && Config.ENABLE_ALLIANCES.get()) {
                alliances = allianceManager.findAlliancesFor(organization.id()).stream()
                        .flatMap(alliance -> {
                            java.util.UUID otherId = alliance.otherOrganizationId(organization.id());
                            return manager.findOrganizationById(otherId).stream()
                                    .map(other -> new AllianceView(
                                            alliance.id().toString(),
                                            other.id().toString(),
                                            other.name(),
                                            other.memberCount()
                                    ));
                        })
                        .sorted(Comparator.comparing(AllianceView::organizationName, String.CASE_INSENSITIVE_ORDER))
                        .toList();

                if (organization.hasPermission(
                        player.getUUID(),
                        OrganizationPermission.MANAGE_ALLIANCES
                )) {
                    incomingAllianceRequests = allianceManager.findIncomingRequestsFor(organization.id()).stream()
                            .flatMap(request -> manager.findOrganizationById(request.senderOrganizationId()).stream()
                                    .map(other -> new AllianceRequestView(
                                            request.id().toString(),
                                            other.id().toString(),
                                            other.name(),
                                            other.memberCount()
                                    )))
                            .sorted(Comparator.comparing(AllianceRequestView::organizationName, String.CASE_INSENSITIVE_ORDER))
                            .toList();

                    outgoingAllianceRequests = allianceManager.findOutgoingRequestsFor(organization.id()).stream()
                            .flatMap(request -> manager.findOrganizationById(request.targetOrganizationId()).stream()
                                    .map(other -> new AllianceRequestView(
                                            request.id().toString(),
                                            other.id().toString(),
                                            other.name(),
                                            other.memberCount()
                                    )))
                            .sorted(Comparator.comparing(AllianceRequestView::organizationName, String.CASE_INSENSITIVE_ORDER))
                            .toList();

                    allianceCandidates = allianceManager.findAllianceCandidates(organization.id()).stream()
                            .map(candidate -> new AllianceCandidateView(
                                    candidate.id().toString(),
                                    candidate.name(),
                                    candidate.memberCount()
                            ))
                            .toList();
                }
            }

            if (includeTerritory && Config.ENABLE_TERRITORY.get()) {
                territoryAnchors = territoryManager.anchorsFor(organization.id()).stream()
                        .map(anchor -> new TerritoryAnchorView(
                                anchor.id().toString(),
                                anchor.displayName(),
                                anchor.dimensionId(),
                                anchor.x(),
                                anchor.y(),
                                anchor.z(),
                                anchor.tierLevel(),
                                anchor.radiusChunks(),
                                anchor.coveredChunkCount()
                        ))
                        .toList();
            }

            if (includeRecruitment && organization.hasPermission(
                    player.getUUID(),
                    OrganizationPermission.INVITE_MEMBERS
            )) {
                outgoingInvitations = organization.invitations().stream()
                        .map(invitation -> new OutgoingInvitationView(
                                invitation.playerId().toString(),
                                resolveInvitationName(server, invitation)
                        ))
                        .toList();

                recruitablePlayers = server.getPlayerList().getPlayers().stream()
                        .filter(other -> !other.getUUID().equals(player.getUUID()))
                        .filter(other -> manager.findOrganizationForPlayer(
                                other.getUUID()
                        ).isEmpty())
                        .filter(other -> !organization.hasPendingInvite(
                                other.getUUID()
                        ))
                        .map(other -> new RecruitablePlayerView(
                                other.getUUID().toString(),
                                other.getName().getString()
                        ))
                        .toList();
            }
        }

        if (Config.ENABLE_TERRITORY.get() && (includeInfluence || includeTerritoryMap)) {
            Optional<TerritoryInfluenceContext> influence = includeInfluence
                    ? TerritoryApi.findInfluenceFor(player)
                    : Optional.empty();

            if (influence.isPresent()) {
                TerritoryInfluenceContext context = influence.get();
                hasCurrentTerritoryInfluence = true;
                currentTerritoryInfluence = new TerritoryInfluenceView(
                        context.organizationName(),
                        context.anchorName(),
                        context.dimensionId(),
                        context.anchorPosition().getX(),
                        context.anchorPosition().getY(),
                        context.anchorPosition().getZ(),
                        context.tier(),
                        context.radiusChunks(),
                        context.coveredChunks(),
                        (int) Math.round(context.distanceFromAnchor()),
                        context.viewerRelationship().name()
                );
            }

            if (includeTerritoryMap) {
                territoryMapChunks = GuildEngineProfiler.measure(
                        "territory_map_payload",
                        () -> createTerritoryMap(
                                player,
                                territoryManager,
                                manager,
                                territoryMapCenterChunkX,
                                territoryMapCenterChunkZ,
                                territoryMapRadius
                        )
                );
            }
        }

        List<ReceivedInvitationView> receivedInvitations = includeInvitations
                ? manager.findPendingInvitations(player.getUUID()).stream()
                        .map(organization -> new ReceivedInvitationView(
                                organization.id().toString(),
                                organization.name()
                        ))
                        .toList()
                : List.of();

        if (includeRecruitment && result.isEmpty()) {
            openOrganizations = manager.findOpenOrganizations(player.getUUID()).stream()
                    .map(organization -> new OpenOrganizationView(
                            organization.id().toString(),
                            organization.name(),
                            organization.memberCount(),
                            manager.maximumMembersFor(organization)
                    ))
                    .toList();
        }

        return new OrganizationDashboardPayload(
                openScreen,
                initialPanelId,
                Config.ORGANIZATION_SINGULAR.get(),
                Config.ORGANIZATION_PLURAL.get(),
                leaderTitle,
                motto,
                result.isPresent(),
                organizationName,
                EmblemView.from(emblem),
                viewerRoleId,
                memberCount,
                maximumMembers,
                Config.MAX_MEMBERS.get(),
                friendlyFire,
                recruitmentModeId,
                organizationTier,
                hasNextOrganizationTier,
                nextOrganizationTier,
                organizationTierCount,
                createFeatureFlags(),
                viewerPermissionFlags,
                members,
                receivedInvitations,
                openOrganizations,
                outgoingInvitations,
                recruitablePlayers,
                roles,
                chatMessages,
                activityLog,
                treasuryCapacity,
                viewerCanViewTreasury,
                viewerCanDepositTreasury,
                viewerCanWithdrawTreasury,
                treasuryCategories,
                treasuryStacks,
                inventoryCapacity,
                inventoryStacks,
                missions,
                alliances,
                incomingAllianceRequests,
                outgoingAllianceRequests,
                allianceCandidates,
                territoryAnchors,
                hasCurrentTerritoryInfluence,
                currentTerritoryInfluence,
                maximumTerritoryFlags,
                includeTerritoryMap,
                territoryMapDimensionId,
                territoryMapCenterChunkX,
                territoryMapCenterChunkZ,
                territoryMapRadius,
                territoryMapChunks
        );
    }

    private static List<ActivityLogView> recentActivityLog(Organization organization) {
        List<OrganizationActivityLogEntry> entries = organization.activityLog();
        int start = Math.max(0, entries.size() - 200);

        return entries.subList(start, entries.size()).stream()
                .map(entry -> new ActivityLogView(
                        entry.id().toString(),
                        entry.categoryId(),
                        entry.actionId(),
                        entry.actorId().toString(),
                        entry.actorName(),
                        entry.subject(),
                        entry.detail(),
                        entry.createdAtMillis()
                ))
                .toList();
    }

    private static TierView tierView(OrganizationTierDefinition tier) {
        return new TierView(
                tier.id(),
                tier.displayName(),
                OrganizationTierCatalog.levelOf(tier),
                Math.min(tier.maximumMembers(), Config.MAX_MEMBERS.get()),
                Math.min(tier.treasurySlots(), Config.TREASURY_MAX_SLOTS.get()),
                Math.min(tier.treasuryStackLimit(), Config.TREASURY_MAX_STACK_LIMIT.get()),
                Math.min(tier.maximumActiveMissions(), Config.MAX_ACTIVE_MISSIONS_PER_ORGANIZATION.get()),
                Math.min(tier.maximumStandards(), Config.MAX_FLAGS_PER_ORGANIZATION.get()),
                Math.min(tier.maximumCustomRoles(), Config.MAX_CUSTOM_ROLES.get()),
                tier.requiredMembers(),
                tier.upgradeItemId(),
                tier.upgradeItemCount()
        );
    }

    private static int permissionsForMember(Organization organization, ServerPlayer player) {
        int flags = 0;

        for (OrganizationPermission permission : OrganizationPermission.values()) {
            if (organization.hasPermission(player.getUUID(), permission)) {
                flags |= permissionFlag(permission);
            }
        }

        return flags;
    }

    private static int permissionsForRole(OrganizationRole role) {
        int flags = 0;

        for (OrganizationPermission permission : OrganizationPermission.values()) {
            if (role.hasPermission(permission)) {
                flags |= permissionFlag(permission);
            }
        }

        return flags;
    }

    private static String resolvePlayerName(MinecraftServer server, OrganizationMember member) {
        ServerPlayer online = server.getPlayerList().getPlayer(member.playerId());

        if (online != null) {
            return online.getName().getString();
        }

        if (!member.lastKnownName().isBlank()) {
            return member.lastKnownName();
        }

        return "";
    }

    private static String resolveInvitationName(
            MinecraftServer server,
            OrganizationInvitation invitation
    ) {
        ServerPlayer online = server.getPlayerList().getPlayer(invitation.playerId());

        if (online != null) {
            return online.getName().getString();
        }

        if (!invitation.lastKnownName().isBlank()) {
            return invitation.lastKnownName();
        }

        return "";
    }


    private static String resolveMissionRoleName(Organization organization, String roleId) {
        if (roleId == null || roleId.isBlank()) {
            return "";
        }
        OrganizationRole role = organization.getRole(roleId);
        return role == null ? roleId : role.displayName();
    }

    private static String resolveMissionMemberName(
            MinecraftServer server,
            Organization organization,
            UUID playerId
    ) {
        OrganizationMember member = organization.getMember(playerId);

        if (member != null) {
            return resolvePlayerName(server, member);
        }

        return "";
    }

    private static String objectiveDetail(MissionObjective objective) {
        return switch (objective.type()) {
            case FREEFORM -> "";
            case KILL_ENTITY, GATHER_ITEM, DELIVER_ITEM -> objective.targetId();
            case VISIT_LOCATION -> objective.locationX() + ", "
                    + objective.locationY() + ", "
                    + objective.locationZ()
                    + "  r=" + objective.locationRadius();
        };
    }

    private static List<TreasuryCategoryView> createTreasuryCategoryViews() {
        return TreasuryCategoryCatalog.categories().stream()
                .map(OrganizationDashboardSnapshotFactory::toTreasuryCategoryView)
                .toList();
    }

    private static TreasuryCategoryView toTreasuryCategoryView(TreasuryCategoryDefinition definition) {
        return new TreasuryCategoryView(definition.id(), definition.displayName());
    }

    private static List<TreasuryStackView> createInventoryStackViews(ServerPlayer player) {
        List<TreasuryStackView> items = new ArrayList<>();

        for (int slot = 0; slot < PlayerInventorySlots.MAIN_INVENTORY_SIZE; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);

            if (!stack.isEmpty()) {
                items.add(TreasuryStackView.from(
                        slot,
                        stack,
                        TreasuryCategoryCatalog.categoryIdFor(stack)
                ));
            }
        }

        return List.copyOf(items);
    }

    private static String resolveChatRoleName(
            Organization organization,
            OrganizationChatMessage message
    ) {
        if (organization.isOwner(message.senderId())) {
            return organization.settings().leaderTitleOrDefault(Config.LEADER_TITLE.get());
        }

        OrganizationRole role = organization.getRole(message.senderRoleId());

        if (role != null) {
            return role.displayName();
        }

        return "";
    }

    private static List<TerritoryMapChunkView> createTerritoryMap(
            ServerPlayer player,
            TerritoryManager territoryManager,
            OrganizationManager manager,
            int centerChunkX,
            int centerChunkZ,
            int radius
    ) {
        List<TerritoryMapChunkView> cells = new ArrayList<>();
        Map<UUID, EmblemView> emblemCache = new HashMap<>();
        ServerLevel serverLevel = (ServerLevel) player.level();
        TerritoryManager.InfluenceQuery influenceQuery =
                territoryManager.createInfluenceQuery(serverLevel, player.getUUID());
        int sampleY = player.blockPosition().getY();
        int playerChunkX = player.blockPosition().getX() >> 4;
        int playerChunkZ = player.blockPosition().getZ() >> 4;

        for (int relativeZ = -radius; relativeZ <= radius; relativeZ++) {
            for (int relativeX = -radius; relativeX <= radius; relativeX++) {
                int chunkX = centerChunkX + relativeX;
                int chunkZ = centerChunkZ + relativeZ;
                boolean playerChunk = chunkX == playerChunkX && chunkZ == playerChunkZ;
                TerritoryMapTerrainSample terrain = TerritoryApi.sampleTerrainForMap(
                        serverLevel,
                        chunkX,
                        chunkZ,
                        mapSamplesPerChunk(radius)
                );

                List<TerritoryInfluenceContext> influences = influenceQuery.findInfluencesAt(
                        new BlockPos(chunkX << 4, sampleY, chunkZ << 4)
                );

                if (influences.isEmpty()) {
                    cells.add(TerritoryMapChunkView.empty(
                            chunkX,
                            chunkZ,
                            terrain.argbColor(),
                            terrain.height(),
                            terrain.surfaceBlockId(),
                            terrain.loaded(),
                            terrain.pixelColors(),
                            playerChunk
                    ));
                    continue;
                }

                TerritoryInfluenceContext context = influences.getFirst();
                int anchorChunkX = context.anchorPosition().getX() >> 4;
                int anchorChunkZ = context.anchorPosition().getZ() >> 4;

                EmblemView controllingEmblem = emblemCache.computeIfAbsent(
                        context.organizationId(),
                        organizationId -> manager.findOrganizationById(organizationId)
                                .map(organization -> EmblemView.from(organization.emblem()))
                                .orElse(EmblemView.defaultView())
                );

                cells.add(new TerritoryMapChunkView(
                        chunkX,
                        chunkZ,
                        terrain.argbColor(),
                        terrain.height(),
                        terrain.surfaceBlockId(),
                        terrain.loaded(),
                        terrain.pixelColors(),
                        context.viewerRelationship().name(),
                        context.organizationName(),
                        context.anchorName(),
                        context.anchorId().toString(),
                        chunkX == anchorChunkX && chunkZ == anchorChunkZ,
                        context.tier(),
                        influences.size(),
                        playerChunk,
                        controllingEmblem
                ));
            }
        }

        return List.copyOf(cells);
    }

    private static int mapSamplesPerChunk(int radius) {
        if (radius <= 6) {
            return 6;
        }
        if (radius <= 9) {
            return 4;
        }
        return 3;
    }

    private static int clampTerritoryMapRadius(int radius) {
        return Math.max(
                MIN_TERRITORY_MAP_RADIUS,
                Math.min(MAX_TERRITORY_MAP_RADIUS, radius)
        );
    }

    private static String normalizePanelId(String panelId) {
        if (panelId == null || panelId.isBlank()) {
            return "dashboard";
        }
        return switch (panelId) {
            case "dashboard", "members", "recruit", "invitations", "roles",
                    "emblem", "chat", "activity", "treasury", "missions", "create_mission",
                    "alliances", "territory", "settings" -> panelId;
            default -> "dashboard";
        };
    }

    private static int createFeatureFlags() {
        int flags = 0;

        if (Config.ENABLE_CHAT.get()) flags |= FEATURE_CHAT;
        if (Config.ENABLE_TREASURY.get()) flags |= FEATURE_TREASURY;
        if (Config.ENABLE_MISSIONS.get()) flags |= FEATURE_MISSIONS;
        if (Config.ENABLE_TERRITORY.get()) flags |= FEATURE_TERRITORY;
        if (Config.ENABLE_ALLIANCES.get()) flags |= FEATURE_ALLIANCES;
        if (Config.ENABLE_EMBLEMS.get()) flags |= FEATURE_EMBLEMS;

        return flags;
    }

}
