package net.zic.guildengine.network.payload;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.zic.guildengine.Config;
import net.zic.guildengine.emblem.OrganizationEmblem;
import net.zic.guildengine.chat.OrganizationChatMessage;
import net.zic.guildengine.chat.OrganizationChatService;
import net.zic.guildengine.GuildEngine;
import net.zic.guildengine.alliance.AllianceManager;
import net.zic.guildengine.alliance.AllianceRequest;
import net.zic.guildengine.alliance.OrganizationAlliance;
import net.zic.guildengine.mission.MissionAssignmentMode;
import net.zic.guildengine.mission.MissionManager;
import net.zic.guildengine.mission.MissionObjectiveType;
import net.zic.guildengine.mission.MissionStatus;
import net.zic.guildengine.mission.OrganizationMission;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationInvitation;
import net.zic.guildengine.organization.OrganizationManager;
import net.zic.guildengine.organization.OrganizationMember;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.OrganizationRole;
import net.zic.guildengine.organization.RecruitmentMode;
import net.zic.guildengine.api.territory.TerritoryApi;
import net.zic.guildengine.api.territory.TerritoryInfluenceContext;
import net.zic.guildengine.territory.TerritoryAnchor;
import net.zic.guildengine.territory.TerritoryManager;
import net.zic.guildengine.treasury.TreasuryManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public record OrganizationDashboardPayload(
        boolean openScreen,
        String initialPanelId,
        String singularName,
        String pluralName,
        String leaderTitle,
        String motto,
        boolean hasOrganization,
        String organizationName,
        EmblemView emblem,
        String viewerRoleId,
        int memberCount,
        int maximumMembers,
        int serverMaximumMembers,
        boolean friendlyFire,
        String recruitmentModeId,
        int featureFlags,
        int viewerPermissionFlags,
        List<MemberView> members,
        List<ReceivedInvitationView> receivedInvitations,
        List<OpenOrganizationView> openOrganizations,
        List<OutgoingInvitationView> outgoingInvitations,
        List<RecruitablePlayerView> recruitablePlayers,
        List<RoleView> roles,
        List<ChatMessageView> chatMessages,
        int treasuryCapacity,
        boolean viewerCanViewTreasury,
        boolean viewerCanDepositTreasury,
        boolean viewerCanWithdrawTreasury,
        List<TreasuryStackView> treasuryStacks,
        List<TreasuryStackView> inventoryStacks,
        List<MissionView> missions,
        List<AllianceView> alliances,
        List<AllianceRequestView> incomingAllianceRequests,
        List<AllianceRequestView> outgoingAllianceRequests,
        List<AllianceCandidateView> allianceCandidates,
        List<TerritoryAnchorView> territoryAnchors,
        boolean hasCurrentTerritoryInfluence,
        TerritoryInfluenceView currentTerritoryInfluence,
        int maximumTerritoryFlags,
        String territoryMapDimensionId,
        int territoryMapCenterChunkX,
        int territoryMapCenterChunkZ,
        int territoryMapRadius,
        List<TerritoryMapChunkView> territoryMapChunks
) implements CustomPacketPayload {

    public static final int FEATURE_CHAT = 1;
    public static final int FEATURE_TREASURY = 1 << 1;
    public static final int FEATURE_MISSIONS = 1 << 2;
    public static final int FEATURE_TERRITORY = 1 << 3;
    public static final int FEATURE_ALLIANCES = 1 << 4;
    public static final int FEATURE_EMBLEMS = 1 << 5;

    public static final int DEFAULT_TERRITORY_MAP_RADIUS = 6;
    public static final int MIN_TERRITORY_MAP_RADIUS = 3;
    public static final int MAX_TERRITORY_MAP_RADIUS = 10;

    public static final Type<OrganizationDashboardPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(
                    GuildEngine.MODID,
                    "organization_dashboard"
            ));

    private static final StreamCodec<ByteBuf, List<MemberView>> MEMBER_LIST_CODEC =
            MemberView.STREAM_CODEC.apply(ByteBufCodecs.list(256));

    private static final StreamCodec<ByteBuf, List<ReceivedInvitationView>> RECEIVED_INVITE_LIST_CODEC =
            ReceivedInvitationView.STREAM_CODEC.apply(ByteBufCodecs.list(256));

    private static final StreamCodec<ByteBuf, List<OpenOrganizationView>> OPEN_ORGANIZATION_LIST_CODEC =
            OpenOrganizationView.STREAM_CODEC.apply(ByteBufCodecs.list(256));

    private static final StreamCodec<ByteBuf, List<OutgoingInvitationView>> OUTGOING_INVITE_LIST_CODEC =
            OutgoingInvitationView.STREAM_CODEC.apply(ByteBufCodecs.list(256));

    private static final StreamCodec<ByteBuf, List<RecruitablePlayerView>> RECRUITABLE_PLAYER_LIST_CODEC =
            RecruitablePlayerView.STREAM_CODEC.apply(ByteBufCodecs.list(256));

    private static final StreamCodec<ByteBuf, List<RoleView>> ROLE_LIST_CODEC =
            RoleView.STREAM_CODEC.apply(ByteBufCodecs.list(256));

    private static final StreamCodec<ByteBuf, List<ChatMessageView>> CHAT_MESSAGE_LIST_CODEC =
            ChatMessageView.STREAM_CODEC.apply(ByteBufCodecs.list(64));

    private static final StreamCodec<ByteBuf, List<TreasuryStackView>> TREASURY_STACK_LIST_CODEC =
            TreasuryStackView.STREAM_CODEC.apply(ByteBufCodecs.list(540));

    private static final StreamCodec<ByteBuf, List<MissionView>> MISSION_LIST_CODEC =
            MissionView.STREAM_CODEC.apply(ByteBufCodecs.list(64));

    private static final StreamCodec<ByteBuf, List<AllianceView>> ALLIANCE_LIST_CODEC =
            AllianceView.STREAM_CODEC.apply(ByteBufCodecs.list(256));

    private static final StreamCodec<ByteBuf, List<AllianceRequestView>> ALLIANCE_REQUEST_LIST_CODEC =
            AllianceRequestView.STREAM_CODEC.apply(ByteBufCodecs.list(256));

    private static final StreamCodec<ByteBuf, List<AllianceCandidateView>> ALLIANCE_CANDIDATE_LIST_CODEC =
            AllianceCandidateView.STREAM_CODEC.apply(ByteBufCodecs.list(256));

    private static final StreamCodec<ByteBuf, List<TerritoryAnchorView>> TERRITORY_ANCHOR_LIST_CODEC =
            TerritoryAnchorView.STREAM_CODEC.apply(ByteBufCodecs.list(256));

    private static final StreamCodec<ByteBuf, List<TerritoryMapChunkView>> TERRITORY_MAP_CHUNK_LIST_CODEC =
            TerritoryMapChunkView.STREAM_CODEC.apply(ByteBufCodecs.list(1024));

    public static final StreamCodec<ByteBuf, OrganizationDashboardPayload> STREAM_CODEC =
            StreamCodec.ofMember(
                    OrganizationDashboardPayload::encode,
                    OrganizationDashboardPayload::decode
            );

    private void encode(ByteBuf buffer) {
        ByteBufCodecs.BOOL.encode(buffer, openScreen);
        ByteBufCodecs.STRING_UTF8.encode(buffer, initialPanelId);
        ByteBufCodecs.STRING_UTF8.encode(buffer, singularName);
        ByteBufCodecs.STRING_UTF8.encode(buffer, pluralName);
        ByteBufCodecs.STRING_UTF8.encode(buffer, leaderTitle);
        ByteBufCodecs.STRING_UTF8.encode(buffer, motto);
        ByteBufCodecs.BOOL.encode(buffer, hasOrganization);
        ByteBufCodecs.STRING_UTF8.encode(buffer, organizationName);
        EmblemView.STREAM_CODEC.encode(buffer, emblem);
        ByteBufCodecs.STRING_UTF8.encode(buffer, viewerRoleId);
        ByteBufCodecs.VAR_INT.encode(buffer, memberCount);
        ByteBufCodecs.VAR_INT.encode(buffer, maximumMembers);
        ByteBufCodecs.VAR_INT.encode(buffer, serverMaximumMembers);
        ByteBufCodecs.BOOL.encode(buffer, friendlyFire);
        ByteBufCodecs.STRING_UTF8.encode(buffer, recruitmentModeId);
        ByteBufCodecs.VAR_INT.encode(buffer, featureFlags);
        ByteBufCodecs.VAR_INT.encode(buffer, viewerPermissionFlags);
        MEMBER_LIST_CODEC.encode(buffer, members);
        RECEIVED_INVITE_LIST_CODEC.encode(buffer, receivedInvitations);
        OPEN_ORGANIZATION_LIST_CODEC.encode(buffer, openOrganizations);
        OUTGOING_INVITE_LIST_CODEC.encode(buffer, outgoingInvitations);
        RECRUITABLE_PLAYER_LIST_CODEC.encode(buffer, recruitablePlayers);
        ROLE_LIST_CODEC.encode(buffer, roles);
        CHAT_MESSAGE_LIST_CODEC.encode(buffer, chatMessages);
        ByteBufCodecs.VAR_INT.encode(buffer, treasuryCapacity);
        ByteBufCodecs.BOOL.encode(buffer, viewerCanViewTreasury);
        ByteBufCodecs.BOOL.encode(buffer, viewerCanDepositTreasury);
        ByteBufCodecs.BOOL.encode(buffer, viewerCanWithdrawTreasury);
        TREASURY_STACK_LIST_CODEC.encode(buffer, treasuryStacks);
        TREASURY_STACK_LIST_CODEC.encode(buffer, inventoryStacks);
        MISSION_LIST_CODEC.encode(buffer, missions);
        ALLIANCE_LIST_CODEC.encode(buffer, alliances);
        ALLIANCE_REQUEST_LIST_CODEC.encode(buffer, incomingAllianceRequests);
        ALLIANCE_REQUEST_LIST_CODEC.encode(buffer, outgoingAllianceRequests);
        ALLIANCE_CANDIDATE_LIST_CODEC.encode(buffer, allianceCandidates);
        TERRITORY_ANCHOR_LIST_CODEC.encode(buffer, territoryAnchors);
        ByteBufCodecs.BOOL.encode(buffer, hasCurrentTerritoryInfluence);
        TerritoryInfluenceView.STREAM_CODEC.encode(buffer, currentTerritoryInfluence);
        ByteBufCodecs.VAR_INT.encode(buffer, maximumTerritoryFlags);
        ByteBufCodecs.STRING_UTF8.encode(buffer, territoryMapDimensionId);
        ByteBufCodecs.VAR_INT.encode(buffer, territoryMapCenterChunkX);
        ByteBufCodecs.VAR_INT.encode(buffer, territoryMapCenterChunkZ);
        ByteBufCodecs.VAR_INT.encode(buffer, territoryMapRadius);
        TERRITORY_MAP_CHUNK_LIST_CODEC.encode(buffer, territoryMapChunks);
    }

    private static OrganizationDashboardPayload decode(ByteBuf buffer) {
        return new OrganizationDashboardPayload(
                ByteBufCodecs.BOOL.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.BOOL.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                EmblemView.STREAM_CODEC.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.BOOL.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                MEMBER_LIST_CODEC.decode(buffer),
                RECEIVED_INVITE_LIST_CODEC.decode(buffer),
                OPEN_ORGANIZATION_LIST_CODEC.decode(buffer),
                OUTGOING_INVITE_LIST_CODEC.decode(buffer),
                RECRUITABLE_PLAYER_LIST_CODEC.decode(buffer),
                ROLE_LIST_CODEC.decode(buffer),
                CHAT_MESSAGE_LIST_CODEC.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.BOOL.decode(buffer),
                ByteBufCodecs.BOOL.decode(buffer),
                ByteBufCodecs.BOOL.decode(buffer),
                TREASURY_STACK_LIST_CODEC.decode(buffer),
                TREASURY_STACK_LIST_CODEC.decode(buffer),
                MISSION_LIST_CODEC.decode(buffer),
                ALLIANCE_LIST_CODEC.decode(buffer),
                ALLIANCE_REQUEST_LIST_CODEC.decode(buffer),
                ALLIANCE_REQUEST_LIST_CODEC.decode(buffer),
                ALLIANCE_CANDIDATE_LIST_CODEC.decode(buffer),
                TERRITORY_ANCHOR_LIST_CODEC.decode(buffer),
                ByteBufCodecs.BOOL.decode(buffer),
                TerritoryInfluenceView.STREAM_CODEC.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                TERRITORY_MAP_CHUNK_LIST_CODEC.decode(buffer)
        );
    }

    public static OrganizationDashboardPayload openFor(ServerPlayer player) {
        return openFor(player, "dashboard");
    }

    public static OrganizationDashboardPayload openFor(
            ServerPlayer player,
            String initialPanelId
    ) {
        return createFor(
                player,
                true,
                initialPanelId == null ? "dashboard" : initialPanelId,
                player.blockPosition().getX() >> 4,
                player.blockPosition().getZ() >> 4,
                DEFAULT_TERRITORY_MAP_RADIUS
        );
    }

    public static OrganizationDashboardPayload syncFor(ServerPlayer player) {
        return createFor(
                player,
                false,
                "dashboard",
                player.blockPosition().getX() >> 4,
                player.blockPosition().getZ() >> 4,
                DEFAULT_TERRITORY_MAP_RADIUS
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
                "dashboard",
                centerChunkX,
                centerChunkZ,
                clampTerritoryMapRadius(radius)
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
            int requestedMapRadius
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

        List<MemberView> members = List.of();
        List<OpenOrganizationView> openOrganizations = List.of();
        List<OutgoingInvitationView> outgoingInvitations = List.of();
        List<RecruitablePlayerView> recruitablePlayers = List.of();
        List<RoleView> roles = List.of();
        List<ChatMessageView> chatMessages = List.of();
        int treasuryCapacity = 0;
        boolean viewerCanViewTreasury = false;
        boolean viewerCanDepositTreasury = false;
        boolean viewerCanWithdrawTreasury = false;
        List<TreasuryStackView> treasuryStacks = List.of();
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

            OrganizationMember viewer = organization.getMember(player.getUUID());

            if (viewer != null) {
                viewerRoleId = viewer.roleId();
            }

            viewerPermissionFlags = permissionsForMember(organization, player);

            members = organization.members().stream()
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

            roles = organization.roles().stream()
                    .sorted(Comparator.comparingInt(OrganizationRole::priority).reversed())
                    .map(role -> new RoleView(
                            role.id(),
                            role.displayName(),
                            role.priority(),
                            permissionsForRole(role)
                    ))
                    .toList();

            if (Config.ENABLE_CHAT.get()) {
                chatMessages = OrganizationChatService.get(server)
                        .history(organization.id())
                        .stream()
                        .map(message -> new ChatMessageView(
                                message.senderName(),
                                message.senderRoleId(),
                                resolveChatRoleName(organization, message),
                                message.message()
                        ))
                        .toList();
            }

            if (Config.ENABLE_TREASURY.get()) {
                treasuryCapacity = treasuryManager.capacityFor(organization);
                viewerCanViewTreasury = treasuryManager.canView(organization, player.getUUID());
                viewerCanDepositTreasury = treasuryManager.canDeposit(organization, player.getUUID());
                viewerCanWithdrawTreasury = treasuryManager.canWithdraw(organization, player.getUUID());
                if (viewerCanViewTreasury) {
                    treasuryStacks = organization.treasury().occupiedSlots(treasuryCapacity).stream()
                            .map(slot -> TreasuryStackView.from(slot.slot(), slot.stack()))
                            .toList();
                }
                if (viewerCanDepositTreasury
                        || organization.hasPermission(player.getUUID(), OrganizationPermission.ASSIGN_MISSIONS)) {
                    inventoryStacks = createInventoryStackViews(player);
                }
            }

            if (Config.ENABLE_MISSIONS.get()) {
                missionManager.expireOrganizationMissions(organization);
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
                        .map(mission -> new MissionView(
                                mission.id().toString(),
                                mission.title(),
                                mission.description(),
                                mission.rewardText(),
                                mission.hasItemReward() ? mission.itemReward().getHoverName().getString() : "",
                                mission.itemRewardCount(),
                                mission.unclaimedItemRewardCount(),
                                mission.assignmentMode().id(),
                                mission.assignedMemberId() == null
                                        ? ""
                                        : resolveMissionMemberName(server, organization, mission.assignedMemberId()),
                                resolveMissionMemberName(server, organization, mission.assignedById()),
                                mission.status().id(),
                                mission.objective().type().id(),
                                objectiveDetail(mission),
                                mission.objective().progress(),
                                mission.objective().requiredAmount(),
                                mission.objectiveComplete(),
                                mission.automaticCompletion(),
                                mission.expiresAt(),
                                mission.hasDeadline() ? Math.max(0L, mission.remainingMillis(now) / 1000L) : 0L,
                                mission.isAssignedTo(player.getUUID()),
                                MissionManager.canReview(organization, player.getUUID(), mission),
                                MissionManager.canCancel(organization, player.getUUID(), mission),
                                MissionManager.canClaimOpenMission(organization, player.getUUID(), mission),
                                mission.isAssignedTo(player.getUUID())
                                        && mission.status() == MissionStatus.COMPLETED
                                        && mission.hasUnclaimedItemReward(),
                                MissionManager.canReclaimExpiredReward(organization, player.getUUID(), mission),
                                mission.assignmentMode() == MissionAssignmentMode.OPEN
                                        && mission.isAssignedTo(player.getUUID())
                                        && mission.status() == MissionStatus.ASSIGNED
                                        && !(mission.objective().type() == MissionObjectiveType.DELIVER_ITEM
                                                && mission.objective().progress() > 0)
                        ))
                        .toList();
            }

            if (Config.ENABLE_ALLIANCES.get()) {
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

            if (Config.ENABLE_TERRITORY.get()) {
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

            if (organization.hasPermission(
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

        if (Config.ENABLE_TERRITORY.get()) {
            Optional<TerritoryInfluenceContext> influence =
                    TerritoryApi.findInfluenceFor(player);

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

            territoryMapChunks = createTerritoryMap(
                    player,
                    territoryManager,
                    manager,
                    territoryMapCenterChunkX,
                    territoryMapCenterChunkZ,
                    territoryMapRadius
            );
        }

        List<ReceivedInvitationView> receivedInvitations =
                manager.findPendingInvitations(player.getUUID()).stream()
                        .map(organization -> new ReceivedInvitationView(
                                organization.id().toString(),
                                organization.name()
                        ))
                        .toList();

        if (result.isEmpty()) {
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
                createFeatureFlags(),
                viewerPermissionFlags,
                members,
                receivedInvitations,
                openOrganizations,
                outgoingInvitations,
                recruitablePlayers,
                roles,
                chatMessages,
                treasuryCapacity,
                viewerCanViewTreasury,
                viewerCanDepositTreasury,
                viewerCanWithdrawTreasury,
                treasuryStacks,
                inventoryStacks,
                missions,
                alliances,
                incomingAllianceRequests,
                outgoingAllianceRequests,
                allianceCandidates,
                territoryAnchors,
                hasCurrentTerritoryInfluence,
                currentTerritoryInfluence,
                Config.MAX_FLAGS_PER_ORGANIZATION.get(),
                territoryMapDimensionId,
                territoryMapCenterChunkX,
                territoryMapCenterChunkZ,
                territoryMapRadius,
                territoryMapChunks
        );
    }

    public boolean featureEnabled(int feature) {
        return (featureFlags & feature) != 0;
    }

    public boolean viewerIsOwner() {
        return Organization.OWNER_ROLE_ID.equals(viewerRoleId);
    }

    public boolean viewerHasPermission(OrganizationPermission permission) {
        return (viewerPermissionFlags & permissionFlag(permission)) != 0;
    }

    public static int permissionFlag(OrganizationPermission permission) {
        return 1 << permission.ordinal();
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

    private static String resolveMissionMemberName(
            MinecraftServer server,
            Organization organization,
            java.util.UUID playerId
    ) {
        OrganizationMember member = organization.getMember(playerId);

        if (member != null) {
            return resolvePlayerName(server, member);
        }

        return "";
    }

    private static String objectiveDetail(OrganizationMission mission) {
        return switch (mission.objective().type()) {
            case FREEFORM -> "";
            case KILL_ENTITY, GATHER_ITEM, DELIVER_ITEM -> mission.objective().targetId();
            case VISIT_LOCATION -> mission.objective().locationX() + ", "
                    + mission.objective().locationY() + ", "
                    + mission.objective().locationZ()
                    + "  r=" + mission.objective().locationRadius();
        };
    }

    private static List<TreasuryStackView> createInventoryStackViews(ServerPlayer player) {
        List<TreasuryStackView> items = new ArrayList<>();

        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);

            if (!stack.isEmpty()) {
                items.add(TreasuryStackView.from(slot, stack));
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
        int sampleY = player.blockPosition().getY();
        int playerChunkX = player.blockPosition().getX() >> 4;
        int playerChunkZ = player.blockPosition().getZ() >> 4;

        for (int relativeZ = -radius; relativeZ <= radius; relativeZ++) {
            for (int relativeX = -radius; relativeX <= radius; relativeX++) {
                int chunkX = centerChunkX + relativeX;
                int chunkZ = centerChunkZ + relativeZ;
                boolean playerChunk = chunkX == playerChunkX && chunkZ == playerChunkZ;

                List<TerritoryInfluenceContext> influences = territoryManager.findInfluencesAt(
                        player.level(),
                        new BlockPos(chunkX << 4, sampleY, chunkZ << 4),
                        player.getUUID()
                );

                if (influences.isEmpty()) {
                    cells.add(TerritoryMapChunkView.empty(chunkX, chunkZ, playerChunk));
                    continue;
                }

                TerritoryInfluenceContext context = influences.getFirst();
                int anchorChunkX = context.anchorPosition().getX() >> 4;
                int anchorChunkZ = context.anchorPosition().getZ() >> 4;

                EmblemView controllingEmblem = manager.findOrganizationById(context.organizationId())
                        .map(organization -> EmblemView.from(organization.emblem()))
                        .orElse(EmblemView.defaultView());

                cells.add(new TerritoryMapChunkView(
                        chunkX,
                        chunkZ,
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


    private static int clampTerritoryMapRadius(int radius) {
        return Math.max(
                MIN_TERRITORY_MAP_RADIUS,
                Math.min(MAX_TERRITORY_MAP_RADIUS, radius)
        );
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

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record EmblemView(
            String backgroundId,
            String backgroundColorId,
            String primarySymbolId,
            String primaryColorId,
            String secondarySymbolId,
            String secondaryColorId,
            String borderId,
            String borderColorId,
            int primaryOffsetX,
            int primaryOffsetY,
            int secondaryOffsetX,
            int secondaryOffsetY
    ) {
        public static final StreamCodec<ByteBuf, EmblemView> STREAM_CODEC =
                StreamCodec.ofMember(EmblemView::encode, EmblemView::decode);

        public static EmblemView from(OrganizationEmblem emblem) {
            return new EmblemView(
                    emblem.background().id(),
                    emblem.backgroundColor().id(),
                    emblem.primarySymbol().id(),
                    emblem.primaryColor().id(),
                    emblem.secondarySymbol().id(),
                    emblem.secondaryColor().id(),
                    emblem.border().id(),
                    emblem.borderColor().id(),
                    emblem.primaryOffsetX(),
                    emblem.primaryOffsetY(),
                    emblem.secondaryOffsetX(),
                    emblem.secondaryOffsetY()
            );
        }

        public static EmblemView defaultView() {
            return from(OrganizationEmblem.defaultEmblem());
        }

        public OrganizationEmblem toEmblem() {
            return OrganizationEmblem.fromWire(String.join(";",
                    backgroundId,
                    backgroundColorId,
                    primarySymbolId,
                    primaryColorId,
                    secondarySymbolId,
                    secondaryColorId,
                    borderId,
                    borderColorId,
                    Integer.toString(primaryOffsetX),
                    Integer.toString(primaryOffsetY),
                    Integer.toString(secondaryOffsetX),
                    Integer.toString(secondaryOffsetY)
            )).orElse(OrganizationEmblem.defaultEmblem());
        }

        private void encode(ByteBuf buffer) {
            ByteBufCodecs.STRING_UTF8.encode(buffer, backgroundId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, backgroundColorId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, primarySymbolId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, primaryColorId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, secondarySymbolId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, secondaryColorId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, borderId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, borderColorId);
            ByteBufCodecs.VAR_INT.encode(buffer, primaryOffsetX);
            ByteBufCodecs.VAR_INT.encode(buffer, primaryOffsetY);
            ByteBufCodecs.VAR_INT.encode(buffer, secondaryOffsetX);
            ByteBufCodecs.VAR_INT.encode(buffer, secondaryOffsetY);
        }

        private static EmblemView decode(ByteBuf buffer) {
            return new EmblemView(
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer)
            );
        }
    }

    public record MemberView(
            String playerId,
            String name,
            String roleId,
            boolean owner,
            boolean missionAssignable
    ) {
        public static final StreamCodec<ByteBuf, MemberView> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.STRING_UTF8, MemberView::playerId,
                        ByteBufCodecs.STRING_UTF8, MemberView::name,
                        ByteBufCodecs.STRING_UTF8, MemberView::roleId,
                        ByteBufCodecs.BOOL, MemberView::owner,
                        ByteBufCodecs.BOOL, MemberView::missionAssignable,
                        MemberView::new
                );
    }

    public record ReceivedInvitationView(String organizationId, String organizationName) {
        public static final StreamCodec<ByteBuf, ReceivedInvitationView> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.STRING_UTF8, ReceivedInvitationView::organizationId,
                        ByteBufCodecs.STRING_UTF8, ReceivedInvitationView::organizationName,
                        ReceivedInvitationView::new
                );
    }

    public record OpenOrganizationView(
            String organizationId,
            String organizationName,
            int memberCount,
            int maximumMembers
    ) {
        public static final StreamCodec<ByteBuf, OpenOrganizationView> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.STRING_UTF8, OpenOrganizationView::organizationId,
                        ByteBufCodecs.STRING_UTF8, OpenOrganizationView::organizationName,
                        ByteBufCodecs.VAR_INT, OpenOrganizationView::memberCount,
                        ByteBufCodecs.VAR_INT, OpenOrganizationView::maximumMembers,
                        OpenOrganizationView::new
                );
    }

    public record OutgoingInvitationView(String playerId, String playerName) {
        public static final StreamCodec<ByteBuf, OutgoingInvitationView> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.STRING_UTF8, OutgoingInvitationView::playerId,
                        ByteBufCodecs.STRING_UTF8, OutgoingInvitationView::playerName,
                        OutgoingInvitationView::new
                );
    }

    public record RecruitablePlayerView(String playerId, String playerName) {
        public static final StreamCodec<ByteBuf, RecruitablePlayerView> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.STRING_UTF8, RecruitablePlayerView::playerId,
                        ByteBufCodecs.STRING_UTF8, RecruitablePlayerView::playerName,
                        RecruitablePlayerView::new
                );
    }

    public record RoleView(String roleId, String displayName, int priority, int permissionFlags) {
        public static final StreamCodec<ByteBuf, RoleView> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.STRING_UTF8, RoleView::roleId,
                        ByteBufCodecs.STRING_UTF8, RoleView::displayName,
                        ByteBufCodecs.VAR_INT, RoleView::priority,
                        ByteBufCodecs.VAR_INT, RoleView::permissionFlags,
                        RoleView::new
                );

        public boolean hasPermission(OrganizationPermission permission) {
            return (permissionFlags & permissionFlag(permission)) != 0;
        }

        public Component displayComponent() {
            return switch (roleId) {
                case Organization.OWNER_ROLE_ID -> Component.translatable("gui.guildengine.role.owner");
                case Organization.OFFICER_ROLE_ID -> Component.translatable("gui.guildengine.role.officer");
                case Organization.MEMBER_ROLE_ID -> Component.translatable("gui.guildengine.role.member");
                default -> Component.literal(displayName);
            };
        }
    }

    public record ChatMessageView(String senderName, String roleId, String roleName, String message) {
        public static final StreamCodec<ByteBuf, ChatMessageView> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.STRING_UTF8, ChatMessageView::senderName,
                        ByteBufCodecs.STRING_UTF8, ChatMessageView::roleId,
                        ByteBufCodecs.STRING_UTF8, ChatMessageView::roleName,
                        ByteBufCodecs.STRING_UTF8, ChatMessageView::message,
                        ChatMessageView::new
                );
    }

    public record TreasuryStackView(
            int slot,
            String itemId,
            String displayName,
            int count
    ) {
        public static final StreamCodec<ByteBuf, TreasuryStackView> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, TreasuryStackView::slot,
                        ByteBufCodecs.STRING_UTF8, TreasuryStackView::itemId,
                        ByteBufCodecs.STRING_UTF8, TreasuryStackView::displayName,
                        ByteBufCodecs.VAR_INT, TreasuryStackView::count,
                        TreasuryStackView::new
                );

        public static TreasuryStackView from(int slot, ItemStack stack) {
            return new TreasuryStackView(
                    slot,
                    BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),
                    stack.getHoverName().getString(),
                    stack.getCount()
            );
        }
    }

    public record MissionView(
            String missionId,
            String title,
            String description,
            String rewardText,
            String itemRewardName,
            int itemRewardCount,
            int unclaimedItemRewardCount,
            String assignmentModeId,
            String assignedMemberName,
            String assignedByName,
            String statusId,
            String objectiveTypeId,
            String objectiveDetail,
            int objectiveProgress,
            int objectiveAmount,
            boolean objectiveComplete,
            boolean automaticCompletion,
            long expiresAt,
            long remainingSeconds,
            boolean assignedToViewer,
            boolean viewerCanReview,
            boolean viewerCanCancel,
            boolean viewerCanClaim,
            boolean viewerCanClaimReward,
            boolean viewerCanReclaimReward,
            boolean viewerCanAbandon
    ) {
        public static final StreamCodec<ByteBuf, MissionView> STREAM_CODEC =
                StreamCodec.ofMember(MissionView::encode, MissionView::decode);

        private void encode(ByteBuf buffer) {
            ByteBufCodecs.STRING_UTF8.encode(buffer, missionId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, title);
            ByteBufCodecs.STRING_UTF8.encode(buffer, description);
            ByteBufCodecs.STRING_UTF8.encode(buffer, rewardText);
            ByteBufCodecs.STRING_UTF8.encode(buffer, itemRewardName);
            ByteBufCodecs.VAR_INT.encode(buffer, itemRewardCount);
            ByteBufCodecs.VAR_INT.encode(buffer, unclaimedItemRewardCount);
            ByteBufCodecs.STRING_UTF8.encode(buffer, assignmentModeId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, assignedMemberName);
            ByteBufCodecs.STRING_UTF8.encode(buffer, assignedByName);
            ByteBufCodecs.STRING_UTF8.encode(buffer, statusId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, objectiveTypeId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, objectiveDetail);
            ByteBufCodecs.VAR_INT.encode(buffer, objectiveProgress);
            ByteBufCodecs.VAR_INT.encode(buffer, objectiveAmount);
            ByteBufCodecs.BOOL.encode(buffer, objectiveComplete);
            ByteBufCodecs.BOOL.encode(buffer, automaticCompletion);
            ByteBufCodecs.VAR_LONG.encode(buffer, expiresAt);
            ByteBufCodecs.VAR_LONG.encode(buffer, remainingSeconds);
            ByteBufCodecs.BOOL.encode(buffer, assignedToViewer);
            ByteBufCodecs.BOOL.encode(buffer, viewerCanReview);
            ByteBufCodecs.BOOL.encode(buffer, viewerCanCancel);
            ByteBufCodecs.BOOL.encode(buffer, viewerCanClaim);
            ByteBufCodecs.BOOL.encode(buffer, viewerCanClaimReward);
            ByteBufCodecs.BOOL.encode(buffer, viewerCanReclaimReward);
            ByteBufCodecs.BOOL.encode(buffer, viewerCanAbandon);
        }

        private static MissionView decode(ByteBuf buffer) {
            return new MissionView(
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.VAR_LONG.decode(buffer),
                    ByteBufCodecs.VAR_LONG.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer)
            );
        }

        public boolean isOpen() { return MissionStatus.OPEN.id().equals(statusId); }
        public boolean isAssigned() { return MissionStatus.ASSIGNED.id().equals(statusId); }
        public boolean isReadyForReview() { return MissionStatus.READY_FOR_REVIEW.id().equals(statusId); }
        public boolean isOpenAssignment() { return MissionAssignmentMode.OPEN.id().equals(assignmentModeId); }
        public boolean isExpired() { return MissionStatus.EXPIRED.id().equals(statusId); }
        public boolean hasDeadline() { return expiresAt > 0L; }
        public boolean tracksProgress() { return !MissionObjectiveType.FREEFORM.id().equals(objectiveTypeId); }
        public boolean isTerminal() {
            return MissionStatus.COMPLETED.id().equals(statusId)
                    || MissionStatus.EXPIRED.id().equals(statusId)
                    || MissionStatus.CANCELLED.id().equals(statusId);
        }
    }

    public record AllianceView(
            String allianceId,
            String organizationId,
            String organizationName,
            int memberCount
    ) {
        public static final StreamCodec<ByteBuf, AllianceView> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.STRING_UTF8, AllianceView::allianceId,
                        ByteBufCodecs.STRING_UTF8, AllianceView::organizationId,
                        ByteBufCodecs.STRING_UTF8, AllianceView::organizationName,
                        ByteBufCodecs.VAR_INT, AllianceView::memberCount,
                        AllianceView::new
                );
    }

    public record AllianceRequestView(
            String requestId,
            String organizationId,
            String organizationName,
            int memberCount
    ) {
        public static final StreamCodec<ByteBuf, AllianceRequestView> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.STRING_UTF8, AllianceRequestView::requestId,
                        ByteBufCodecs.STRING_UTF8, AllianceRequestView::organizationId,
                        ByteBufCodecs.STRING_UTF8, AllianceRequestView::organizationName,
                        ByteBufCodecs.VAR_INT, AllianceRequestView::memberCount,
                        AllianceRequestView::new
                );
    }

    public record AllianceCandidateView(
            String organizationId,
            String organizationName,
            int memberCount
    ) {
        public static final StreamCodec<ByteBuf, AllianceCandidateView> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.STRING_UTF8, AllianceCandidateView::organizationId,
                        ByteBufCodecs.STRING_UTF8, AllianceCandidateView::organizationName,
                        ByteBufCodecs.VAR_INT, AllianceCandidateView::memberCount,
                        AllianceCandidateView::new
                );
    }


    public record TerritoryAnchorView(
            String anchorId,
            String displayName,
            String dimensionId,
            int x,
            int y,
            int z,
            int tier,
            int radiusChunks,
            int coveredChunks
    ) {
        public static final StreamCodec<ByteBuf, TerritoryAnchorView> STREAM_CODEC =
                StreamCodec.ofMember(TerritoryAnchorView::encode, TerritoryAnchorView::decode);

        private void encode(ByteBuf buffer) {
            ByteBufCodecs.STRING_UTF8.encode(buffer, anchorId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, displayName);
            ByteBufCodecs.STRING_UTF8.encode(buffer, dimensionId);
            ByteBufCodecs.VAR_INT.encode(buffer, x);
            ByteBufCodecs.VAR_INT.encode(buffer, y);
            ByteBufCodecs.VAR_INT.encode(buffer, z);
            ByteBufCodecs.VAR_INT.encode(buffer, tier);
            ByteBufCodecs.VAR_INT.encode(buffer, radiusChunks);
            ByteBufCodecs.VAR_INT.encode(buffer, coveredChunks);
        }

        private static TerritoryAnchorView decode(ByteBuf buffer) {
            return new TerritoryAnchorView(
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer)
            );
        }
    }

    public record TerritoryInfluenceView(
            String organizationName,
            String anchorName,
            String dimensionId,
            int anchorX,
            int anchorY,
            int anchorZ,
            int tier,
            int radiusChunks,
            int coveredChunks,
            int distanceBlocks,
            String relationshipId
    ) {
        public static final StreamCodec<ByteBuf, TerritoryInfluenceView> STREAM_CODEC =
                StreamCodec.ofMember(TerritoryInfluenceView::encode, TerritoryInfluenceView::decode);

        public static TerritoryInfluenceView empty() {
            return new TerritoryInfluenceView("", "", "", 0, 0, 0, 0, 0, 0, 0, "UNAFFILIATED");
        }

        private void encode(ByteBuf buffer) {
            ByteBufCodecs.STRING_UTF8.encode(buffer, organizationName);
            ByteBufCodecs.STRING_UTF8.encode(buffer, anchorName);
            ByteBufCodecs.STRING_UTF8.encode(buffer, dimensionId);
            ByteBufCodecs.VAR_INT.encode(buffer, anchorX);
            ByteBufCodecs.VAR_INT.encode(buffer, anchorY);
            ByteBufCodecs.VAR_INT.encode(buffer, anchorZ);
            ByteBufCodecs.VAR_INT.encode(buffer, tier);
            ByteBufCodecs.VAR_INT.encode(buffer, radiusChunks);
            ByteBufCodecs.VAR_INT.encode(buffer, coveredChunks);
            ByteBufCodecs.VAR_INT.encode(buffer, distanceBlocks);
            ByteBufCodecs.STRING_UTF8.encode(buffer, relationshipId);
        }

        private static TerritoryInfluenceView decode(ByteBuf buffer) {
            return new TerritoryInfluenceView(
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer)
            );
        }

    }

    public record TerritoryMapChunkView(
            int chunkX,
            int chunkZ,
            String relationshipId,
            String organizationName,
            String anchorName,
            String anchorId,
            boolean anchorChunk,
            int tier,
            int influenceCount,
            boolean playerChunk,
            EmblemView emblem
    ) {
        public static final StreamCodec<ByteBuf, TerritoryMapChunkView> STREAM_CODEC =
                StreamCodec.ofMember(TerritoryMapChunkView::encode, TerritoryMapChunkView::decode);

        public static TerritoryMapChunkView empty(int chunkX, int chunkZ, boolean playerChunk) {
            return new TerritoryMapChunkView(
                    chunkX, chunkZ, "NONE", "", "", "", false, 0, 0, playerChunk, EmblemView.defaultView()
            );
        }

        private void encode(ByteBuf buffer) {
            ByteBufCodecs.VAR_INT.encode(buffer, chunkX);
            ByteBufCodecs.VAR_INT.encode(buffer, chunkZ);
            ByteBufCodecs.STRING_UTF8.encode(buffer, relationshipId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, organizationName);
            ByteBufCodecs.STRING_UTF8.encode(buffer, anchorName);
            ByteBufCodecs.STRING_UTF8.encode(buffer, anchorId);
            ByteBufCodecs.BOOL.encode(buffer, anchorChunk);
            ByteBufCodecs.VAR_INT.encode(buffer, tier);
            ByteBufCodecs.VAR_INT.encode(buffer, influenceCount);
            ByteBufCodecs.BOOL.encode(buffer, playerChunk);
            EmblemView.STREAM_CODEC.encode(buffer, emblem);
        }

        private static TerritoryMapChunkView decode(ByteBuf buffer) {
            return new TerritoryMapChunkView(
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    EmblemView.STREAM_CODEC.decode(buffer)
            );
        }
    }

}
