package net.zic.guildengine.network.payload;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.zic.guildengine.features.emblem.OrganizationEmblem;
import net.zic.guildengine.GuildEngine;
import net.zic.guildengine.features.mission.MissionAssignmentMode;
import net.zic.guildengine.features.mission.MissionObjectiveType;
import net.zic.guildengine.features.mission.MissionStatus;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.OrganizationRoleText;
import net.zic.guildengine.network.payload.dashboard.DashboardPanelId;

import java.util.List;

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
        TierView organizationTier,
        boolean hasNextOrganizationTier,
        TierView nextOrganizationTier,
        int organizationTierCount,
        int featureFlags,
        int viewerPermissionFlags,
        List<MemberView> members,
        List<ReceivedInvitationView> receivedInvitations,
        List<OpenOrganizationView> openOrganizations,
        List<OutgoingInvitationView> outgoingInvitations,
        List<RecruitablePlayerView> recruitablePlayers,
        List<RoleView> roles,
        List<ChatMessageView> chatMessages,
        List<ActivityLogView> activityLog,
        int treasuryCapacity,
        boolean viewerCanViewTreasury,
        boolean viewerCanDepositTreasury,
        boolean viewerCanWithdrawTreasury,
        List<TreasuryCategoryView> treasuryCategories,
        List<TreasuryStackView> treasuryStacks,
        int inventoryCapacity,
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
        boolean territoryMapIncluded,
        String territoryMapDimensionId,
        int territoryMapCenterChunkX,
        int territoryMapCenterChunkZ,
        int territoryMapRadius,
        int territoryMapMaximumRadius,
        int territoryMapRefreshCooldownMillis,
        long territoryMapRequestId,
        List<String> territoryMapAvailableDimensions,
        String territoryMapPlayerDimensionId,
        int territoryMapPlayerBlockX,
        int territoryMapPlayerBlockZ,
        int territoryMapPlayerYaw,
        List<TerritoryMapWaypointView> territoryMapWaypoints,
        List<TerritoryMapPoiView> territoryMapPois,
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
    public static final int MAX_TERRITORY_MAP_RADIUS = 32;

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
            ChatMessageView.STREAM_CODEC.apply(ByteBufCodecs.list(200));

    private static final StreamCodec<ByteBuf, List<ActivityLogView>> ACTIVITY_LOG_LIST_CODEC =
            ActivityLogView.STREAM_CODEC.apply(ByteBufCodecs.list(256));

    private static final StreamCodec<ByteBuf, List<TreasuryCategoryView>> TREASURY_CATEGORY_LIST_CODEC =
            TreasuryCategoryView.STREAM_CODEC.apply(ByteBufCodecs.list(64));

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

    private static final StreamCodec<ByteBuf, List<Integer>> TERRITORY_MAP_SAMPLE_COLOR_LIST_CODEC =
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(256));

    private static final StreamCodec<ByteBuf, List<String>> TERRITORY_MAP_DIMENSION_LIST_CODEC =
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(64));

    private static final StreamCodec<ByteBuf, List<TerritoryMapWaypointView>> TERRITORY_MAP_WAYPOINT_LIST_CODEC =
            TerritoryMapWaypointView.STREAM_CODEC.apply(ByteBufCodecs.list(128));

    private static final StreamCodec<ByteBuf, List<TerritoryMapPoiView>> TERRITORY_MAP_POI_LIST_CODEC =
            TerritoryMapPoiView.STREAM_CODEC.apply(ByteBufCodecs.list(256));

    private static final StreamCodec<ByteBuf, List<TerritoryMapChunkView>> TERRITORY_MAP_CHUNK_LIST_CODEC =
            TerritoryMapChunkView.STREAM_CODEC.apply(ByteBufCodecs.list(5000));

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
        TierView.STREAM_CODEC.encode(buffer, organizationTier);
        ByteBufCodecs.BOOL.encode(buffer, hasNextOrganizationTier);
        TierView.STREAM_CODEC.encode(buffer, nextOrganizationTier);
        ByteBufCodecs.VAR_INT.encode(buffer, organizationTierCount);
        ByteBufCodecs.VAR_INT.encode(buffer, featureFlags);
        ByteBufCodecs.VAR_INT.encode(buffer, viewerPermissionFlags);
        MEMBER_LIST_CODEC.encode(buffer, members);
        RECEIVED_INVITE_LIST_CODEC.encode(buffer, receivedInvitations);
        OPEN_ORGANIZATION_LIST_CODEC.encode(buffer, openOrganizations);
        OUTGOING_INVITE_LIST_CODEC.encode(buffer, outgoingInvitations);
        RECRUITABLE_PLAYER_LIST_CODEC.encode(buffer, recruitablePlayers);
        ROLE_LIST_CODEC.encode(buffer, roles);
        CHAT_MESSAGE_LIST_CODEC.encode(buffer, chatMessages);
        ACTIVITY_LOG_LIST_CODEC.encode(buffer, activityLog);
        ByteBufCodecs.VAR_INT.encode(buffer, treasuryCapacity);
        ByteBufCodecs.BOOL.encode(buffer, viewerCanViewTreasury);
        ByteBufCodecs.BOOL.encode(buffer, viewerCanDepositTreasury);
        ByteBufCodecs.BOOL.encode(buffer, viewerCanWithdrawTreasury);
        TREASURY_CATEGORY_LIST_CODEC.encode(buffer, treasuryCategories);
        TREASURY_STACK_LIST_CODEC.encode(buffer, treasuryStacks);
        ByteBufCodecs.VAR_INT.encode(buffer, inventoryCapacity);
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
        ByteBufCodecs.BOOL.encode(buffer, territoryMapIncluded);
        ByteBufCodecs.STRING_UTF8.encode(buffer, territoryMapDimensionId);
        ByteBufCodecs.VAR_INT.encode(buffer, territoryMapCenterChunkX);
        ByteBufCodecs.VAR_INT.encode(buffer, territoryMapCenterChunkZ);
        ByteBufCodecs.VAR_INT.encode(buffer, territoryMapRadius);
        ByteBufCodecs.VAR_INT.encode(buffer, territoryMapMaximumRadius);
        ByteBufCodecs.VAR_INT.encode(buffer, territoryMapRefreshCooldownMillis);
        ByteBufCodecs.VAR_LONG.encode(buffer, territoryMapRequestId);
        TERRITORY_MAP_DIMENSION_LIST_CODEC.encode(buffer, territoryMapAvailableDimensions);
        ByteBufCodecs.STRING_UTF8.encode(buffer, territoryMapPlayerDimensionId);
        ByteBufCodecs.VAR_INT.encode(buffer, territoryMapPlayerBlockX);
        ByteBufCodecs.VAR_INT.encode(buffer, territoryMapPlayerBlockZ);
        ByteBufCodecs.VAR_INT.encode(buffer, territoryMapPlayerYaw);
        TERRITORY_MAP_WAYPOINT_LIST_CODEC.encode(buffer, territoryMapWaypoints);
        TERRITORY_MAP_POI_LIST_CODEC.encode(buffer, territoryMapPois);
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
                TierView.STREAM_CODEC.decode(buffer),
                ByteBufCodecs.BOOL.decode(buffer),
                TierView.STREAM_CODEC.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                MEMBER_LIST_CODEC.decode(buffer),
                RECEIVED_INVITE_LIST_CODEC.decode(buffer),
                OPEN_ORGANIZATION_LIST_CODEC.decode(buffer),
                OUTGOING_INVITE_LIST_CODEC.decode(buffer),
                RECRUITABLE_PLAYER_LIST_CODEC.decode(buffer),
                ROLE_LIST_CODEC.decode(buffer),
                CHAT_MESSAGE_LIST_CODEC.decode(buffer),
                ACTIVITY_LOG_LIST_CODEC.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.BOOL.decode(buffer),
                ByteBufCodecs.BOOL.decode(buffer),
                ByteBufCodecs.BOOL.decode(buffer),
                TREASURY_CATEGORY_LIST_CODEC.decode(buffer),
                TREASURY_STACK_LIST_CODEC.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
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
                ByteBufCodecs.BOOL.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_LONG.decode(buffer),
                TERRITORY_MAP_DIMENSION_LIST_CODEC.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                TERRITORY_MAP_WAYPOINT_LIST_CODEC.decode(buffer),
                TERRITORY_MAP_POI_LIST_CODEC.decode(buffer),
                TERRITORY_MAP_CHUNK_LIST_CODEC.decode(buffer)
        );
    }

    public static OrganizationDashboardPayload openFor(ServerPlayer player) {
        return OrganizationDashboardSnapshotFactory.openFor(player);
    }

    public static OrganizationDashboardPayload openFor(
            ServerPlayer player,
            String initialPanelId
    ) {
        return OrganizationDashboardSnapshotFactory.openFor(player, initialPanelId);
    }

    public static OrganizationDashboardPayload syncFor(ServerPlayer player) {
        return OrganizationDashboardSnapshotFactory.syncFor(player);
    }

    public static OrganizationDashboardPayload syncForPanel(ServerPlayer player, String panelId) {
        return OrganizationDashboardSnapshotFactory.syncForPanel(player, panelId);
    }

    public static OrganizationDashboardPayload syncForTerritoryMap(
            ServerPlayer player,
            String dimensionId,
            int centerChunkX,
            int centerChunkZ,
            int radius,
            long requestId
    ) {
        return OrganizationDashboardSnapshotFactory.syncForTerritoryMap(
                player,
                dimensionId,
                centerChunkX,
                centerChunkZ,
                radius,
                requestId
        );
    }

    public static OrganizationDashboardPayload createFor(ServerPlayer player) {
        return OrganizationDashboardSnapshotFactory.createFor(player);
    }

    public OrganizationDashboardPayload retainingTerritoryMapFrom(OrganizationDashboardPayload previous) {
        if (territoryMapIncluded
                || previous == null
                || !previous.territoryMapIncluded()
                || !featureEnabled(FEATURE_TERRITORY)) {
            return this;
        }

        return new OrganizationDashboardPayload(
                openScreen,
                initialPanelId,
                singularName,
                pluralName,
                leaderTitle,
                motto,
                hasOrganization,
                organizationName,
                emblem,
                viewerRoleId,
                memberCount,
                maximumMembers,
                serverMaximumMembers,
                friendlyFire,
                recruitmentModeId,
                organizationTier,
                hasNextOrganizationTier,
                nextOrganizationTier,
                organizationTierCount,
                featureFlags,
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
                true,
                previous.territoryMapDimensionId(),
                previous.territoryMapCenterChunkX(),
                previous.territoryMapCenterChunkZ(),
                previous.territoryMapRadius(),
                previous.territoryMapMaximumRadius(),
                previous.territoryMapRefreshCooldownMillis(),
                previous.territoryMapRequestId(),
                previous.territoryMapAvailableDimensions(),
                previous.territoryMapPlayerDimensionId(),
                previous.territoryMapPlayerBlockX(),
                previous.territoryMapPlayerBlockZ(),
                previous.territoryMapPlayerYaw(),
                previous.territoryMapWaypoints(),
                previous.territoryMapPois(),
                previous.territoryMapChunks()
        );
    }

    public OrganizationDashboardPayload mergedWithPreviousPanelData(OrganizationDashboardPayload previous) {
        if (previous == null || openScreen || initialPanelId == null || initialPanelId.isBlank()) {
            return retainingTerritoryMapFrom(previous);
        }

        String panelId = DashboardPanelId.normalize(initialPanelId);
        boolean updateMembers = DashboardPanelId.includesMembers(panelId);
        boolean updateInvitations = DashboardPanelId.includesInvitations(panelId);
        boolean updateRecruitment = DashboardPanelId.includesRecruitment(panelId);
        boolean updateRoles = DashboardPanelId.includesRoles(panelId);
        boolean updateChat = DashboardPanelId.includesChat(panelId);
        boolean updateActivity = DashboardPanelId.includesActivity(panelId);
        boolean updateTreasury = DashboardPanelId.includesTreasury(panelId);
        boolean updateMissions = DashboardPanelId.includesMissions(panelId);
        boolean updateAlliances = DashboardPanelId.includesAlliances(panelId);
        boolean updateTerritory = DashboardPanelId.includesTerritory(panelId);

        return new OrganizationDashboardPayload(
                openScreen,
                initialPanelId,
                singularName,
                pluralName,
                leaderTitle,
                motto,
                hasOrganization,
                organizationName,
                emblem,
                viewerRoleId,
                memberCount,
                maximumMembers,
                serverMaximumMembers,
                friendlyFire,
                recruitmentModeId,
                organizationTier,
                hasNextOrganizationTier,
                nextOrganizationTier,
                organizationTierCount,
                featureFlags,
                viewerPermissionFlags,
                updateMembers ? members : previous.members(),
                updateInvitations ? receivedInvitations : previous.receivedInvitations(),
                updateRecruitment ? openOrganizations : previous.openOrganizations(),
                updateRecruitment ? outgoingInvitations : previous.outgoingInvitations(),
                updateRecruitment ? recruitablePlayers : previous.recruitablePlayers(),
                updateRoles ? roles : previous.roles(),
                updateChat ? chatMessages : previous.chatMessages(),
                updateActivity ? activityLog : previous.activityLog(),
                updateTreasury ? treasuryCapacity : previous.treasuryCapacity(),
                updateTreasury ? viewerCanViewTreasury : previous.viewerCanViewTreasury(),
                updateTreasury ? viewerCanDepositTreasury : previous.viewerCanDepositTreasury(),
                updateTreasury ? viewerCanWithdrawTreasury : previous.viewerCanWithdrawTreasury(),
                updateTreasury ? treasuryCategories : previous.treasuryCategories(),
                updateTreasury ? treasuryStacks : previous.treasuryStacks(),
                updateTreasury ? inventoryCapacity : previous.inventoryCapacity(),
                updateTreasury ? inventoryStacks : previous.inventoryStacks(),
                updateMissions ? missions : previous.missions(),
                updateAlliances ? alliances : previous.alliances(),
                updateAlliances ? incomingAllianceRequests : previous.incomingAllianceRequests(),
                updateAlliances ? outgoingAllianceRequests : previous.outgoingAllianceRequests(),
                updateAlliances ? allianceCandidates : previous.allianceCandidates(),
                updateTerritory ? territoryAnchors : previous.territoryAnchors(),
                updateTerritory ? hasCurrentTerritoryInfluence : previous.hasCurrentTerritoryInfluence(),
                updateTerritory ? currentTerritoryInfluence : previous.currentTerritoryInfluence(),
                maximumTerritoryFlags,
                updateTerritory ? territoryMapIncluded : previous.territoryMapIncluded(),
                updateTerritory ? territoryMapDimensionId : previous.territoryMapDimensionId(),
                updateTerritory ? territoryMapCenterChunkX : previous.territoryMapCenterChunkX(),
                updateTerritory ? territoryMapCenterChunkZ : previous.territoryMapCenterChunkZ(),
                updateTerritory ? territoryMapRadius : previous.territoryMapRadius(),
                updateTerritory ? territoryMapMaximumRadius : previous.territoryMapMaximumRadius(),
                updateTerritory ? territoryMapRefreshCooldownMillis : previous.territoryMapRefreshCooldownMillis(),
                updateTerritory ? territoryMapRequestId : previous.territoryMapRequestId(),
                updateTerritory ? territoryMapAvailableDimensions : previous.territoryMapAvailableDimensions(),
                updateTerritory ? territoryMapPlayerDimensionId : previous.territoryMapPlayerDimensionId(),
                updateTerritory ? territoryMapPlayerBlockX : previous.territoryMapPlayerBlockX(),
                updateTerritory ? territoryMapPlayerBlockZ : previous.territoryMapPlayerBlockZ(),
                updateTerritory ? territoryMapPlayerYaw : previous.territoryMapPlayerYaw(),
                updateTerritory ? territoryMapWaypoints : previous.territoryMapWaypoints(),
                updateTerritory ? territoryMapPois : previous.territoryMapPois(),
                updateTerritory ? territoryMapChunks : previous.territoryMapChunks()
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

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record EmblemView(String encodedEmblem) {
        public static final StreamCodec<ByteBuf, EmblemView> STREAM_CODEC =
                StreamCodec.ofMember(EmblemView::encode, EmblemView::decode);

        public static EmblemView from(OrganizationEmblem emblem) {
            return new EmblemView(emblem.toWire());
        }

        public static EmblemView defaultView() {
            return from(OrganizationEmblem.defaultEmblem());
        }

        public static EmblemView emptyView() {
            return new EmblemView("");
        }

        public OrganizationEmblem toEmblem() {
            return OrganizationEmblem.fromWire(encodedEmblem)
                    .orElse(OrganizationEmblem.defaultEmblem());
        }

        private void encode(ByteBuf buffer) {
            ByteBufCodecs.STRING_UTF8.encode(buffer, encodedEmblem);
        }

        private static EmblemView decode(ByteBuf buffer) {
            return new EmblemView(ByteBufCodecs.STRING_UTF8.decode(buffer));
        }
    }

    public record TierView(
            String id,
            String displayName,
            int level,
            int maximumMembers,
            int treasurySlots,
            int treasuryStackLimit,
            int maximumActiveMissions,
            int maximumStandards,
            int maximumCustomRoles,
            int requiredMembers,
            String upgradeItemId,
            int upgradeItemCount
    ) {
        public static final StreamCodec<ByteBuf, TierView> STREAM_CODEC = StreamCodec.ofMember(
                TierView::encode,
                TierView::decode
        );

        public static TierView empty() {
            return new TierView("", "", 0, 0, 0, 0, 0, 0, 0, 0, "", 0);
        }

        public boolean hasUpgradeItemCost() {
            return !upgradeItemId.isBlank() && upgradeItemCount > 0;
        }

        private void encode(ByteBuf buffer) {
            ByteBufCodecs.STRING_UTF8.encode(buffer, id);
            ByteBufCodecs.STRING_UTF8.encode(buffer, displayName);
            ByteBufCodecs.VAR_INT.encode(buffer, level);
            ByteBufCodecs.VAR_INT.encode(buffer, maximumMembers);
            ByteBufCodecs.VAR_INT.encode(buffer, treasurySlots);
            ByteBufCodecs.VAR_INT.encode(buffer, treasuryStackLimit);
            ByteBufCodecs.VAR_INT.encode(buffer, maximumActiveMissions);
            ByteBufCodecs.VAR_INT.encode(buffer, maximumStandards);
            ByteBufCodecs.VAR_INT.encode(buffer, maximumCustomRoles);
            ByteBufCodecs.VAR_INT.encode(buffer, requiredMembers);
            ByteBufCodecs.STRING_UTF8.encode(buffer, upgradeItemId);
            ByteBufCodecs.VAR_INT.encode(buffer, upgradeItemCount);
        }

        private static TierView decode(ByteBuf buffer) {
            return new TierView(
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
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

    public record RoleView(String roleId, String displayName, int authorityScore, int permissionFlags) {
        public static final StreamCodec<ByteBuf, RoleView> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.STRING_UTF8, RoleView::roleId,
                        ByteBufCodecs.STRING_UTF8, RoleView::displayName,
                        ByteBufCodecs.VAR_INT, RoleView::authorityScore,
                        ByteBufCodecs.VAR_INT, RoleView::permissionFlags,
                        RoleView::new
                );

        public boolean hasPermission(OrganizationPermission permission) {
            return (permissionFlags & permissionFlag(permission)) != 0;
        }

        public Component displayComponent() {
            String fallbackTranslationKey = switch (roleId) {
                case Organization.OWNER_ROLE_ID -> "gui.guildengine.role.owner";
                case Organization.MEMBER_ROLE_ID -> "gui.guildengine.role.member";
                default -> "gui.guildengine.role.member";
            };

            return OrganizationRoleText.component(displayName, fallbackTranslationKey);
        }
    }

    public record ChatMessageView(
            String id,
            String senderId,
            String senderName,
            String roleId,
            String roleName,
            String message,
            long sentAtMillis,
            boolean pinned
    ) {
        public static final StreamCodec<ByteBuf, ChatMessageView> STREAM_CODEC =
                StreamCodec.ofMember(ChatMessageView::encode, ChatMessageView::decode);

        private void encode(ByteBuf buffer) {
            ByteBufCodecs.STRING_UTF8.encode(buffer, id);
            ByteBufCodecs.STRING_UTF8.encode(buffer, senderId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, senderName);
            ByteBufCodecs.STRING_UTF8.encode(buffer, roleId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, roleName);
            ByteBufCodecs.STRING_UTF8.encode(buffer, message);
            ByteBufCodecs.VAR_LONG.encode(buffer, sentAtMillis);
            ByteBufCodecs.BOOL.encode(buffer, pinned);
        }

        private static ChatMessageView decode(ByteBuf buffer) {
            return new ChatMessageView(
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_LONG.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer)
            );
        }
    }

    public record ActivityLogView(
            String id,
            String categoryId,
            String actionId,
            String actorId,
            String actorName,
            String subject,
            String detail,
            long createdAtMillis
    ) {
        public static final StreamCodec<ByteBuf, ActivityLogView> STREAM_CODEC =
                StreamCodec.ofMember(ActivityLogView::encode, ActivityLogView::decode);

        private void encode(ByteBuf buffer) {
            ByteBufCodecs.STRING_UTF8.encode(buffer, id);
            ByteBufCodecs.STRING_UTF8.encode(buffer, categoryId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, actionId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, actorId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, actorName);
            ByteBufCodecs.STRING_UTF8.encode(buffer, subject);
            ByteBufCodecs.STRING_UTF8.encode(buffer, detail);
            ByteBufCodecs.VAR_LONG.encode(buffer, createdAtMillis);
        }

        private static ActivityLogView decode(ByteBuf buffer) {
            return new ActivityLogView(
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_LONG.decode(buffer)
            );
        }
    }

    public record TreasuryCategoryView(
            String id,
            String displayName
    ) {
        public static final StreamCodec<ByteBuf, TreasuryCategoryView> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.STRING_UTF8, TreasuryCategoryView::id,
                        ByteBufCodecs.STRING_UTF8, TreasuryCategoryView::displayName,
                        TreasuryCategoryView::new
                );
    }

    public record TreasuryStackView(
            int slot,
            String itemId,
            String displayName,
            int count,
            String categoryId
    ) {
        public static final StreamCodec<ByteBuf, TreasuryStackView> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, TreasuryStackView::slot,
                        ByteBufCodecs.STRING_UTF8, TreasuryStackView::itemId,
                        ByteBufCodecs.STRING_UTF8, TreasuryStackView::displayName,
                        ByteBufCodecs.VAR_INT, TreasuryStackView::count,
                        ByteBufCodecs.STRING_UTF8, TreasuryStackView::categoryId,
                        TreasuryStackView::new
                );

        public static TreasuryStackView from(int slot, ItemStack stack, String categoryId) {
            return new TreasuryStackView(
                    slot,
                    BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),
                    stack.getHoverName().getString(),
                    stack.getCount(),
                    categoryId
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
            String targetRoleId,
            String targetRoleName,
            int participantCount,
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
            long deadlineDurationSeconds,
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
            ByteBufCodecs.STRING_UTF8.encode(buffer, targetRoleId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, targetRoleName);
            ByteBufCodecs.VAR_INT.encode(buffer, participantCount);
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
            ByteBufCodecs.VAR_LONG.encode(buffer, deadlineDurationSeconds);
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
                    ByteBufCodecs.VAR_INT.decode(buffer),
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
        public boolean isPendingAcceptance() { return MissionStatus.PENDING_ACCEPTANCE.id().equals(statusId); }
        public boolean isAssigned() { return MissionStatus.ASSIGNED.id().equals(statusId); }
        public boolean isReadyForReview() { return MissionStatus.READY_FOR_REVIEW.id().equals(statusId); }
        public boolean isOpenAssignment() { return MissionAssignmentMode.OPEN.id().equals(assignmentModeId); }
        public boolean isCompetitiveAssignment() { return MissionAssignmentMode.COMPETITIVE.id().equals(assignmentModeId); }
        public boolean hasTargetRole() { return !targetRoleId.isBlank(); }
        public boolean isExpired() { return MissionStatus.EXPIRED.id().equals(statusId); }
        public boolean hasDeadline() { return expiresAt > 0L || deadlineDurationSeconds > 0L; }
        public boolean timerAwaitingAcceptance() { return expiresAt <= 0L && deadlineDurationSeconds > 0L && !isTerminal(); }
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

    public record TerritoryMapWaypointView(
            String waypointId,
            String displayName,
            int x,
            int y,
            int z,
            int color
    ) {
        public static final StreamCodec<ByteBuf, TerritoryMapWaypointView> STREAM_CODEC =
                StreamCodec.ofMember(TerritoryMapWaypointView::encode, TerritoryMapWaypointView::decode);

        private void encode(ByteBuf buffer) {
            ByteBufCodecs.STRING_UTF8.encode(buffer, waypointId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, displayName);
            ByteBufCodecs.VAR_INT.encode(buffer, x);
            ByteBufCodecs.VAR_INT.encode(buffer, y);
            ByteBufCodecs.VAR_INT.encode(buffer, z);
            ByteBufCodecs.VAR_INT.encode(buffer, color);
        }

        private static TerritoryMapWaypointView decode(ByteBuf buffer) {
            return new TerritoryMapWaypointView(
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer)
            );
        }

        public int chunkX() {
            return x >> 4;
        }

        public int chunkZ() {
            return z >> 4;
        }
    }

    public record TerritoryMapPoiView(
            String poiId,
            String typeId,
            String label,
            String detail,
            String iconId,
            int x,
            int y,
            int z,
            int color
    ) {
        public static final StreamCodec<ByteBuf, TerritoryMapPoiView> STREAM_CODEC =
                StreamCodec.ofMember(TerritoryMapPoiView::encode, TerritoryMapPoiView::decode);

        private void encode(ByteBuf buffer) {
            ByteBufCodecs.STRING_UTF8.encode(buffer, poiId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, typeId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, label);
            ByteBufCodecs.STRING_UTF8.encode(buffer, detail);
            ByteBufCodecs.STRING_UTF8.encode(buffer, iconId);
            ByteBufCodecs.VAR_INT.encode(buffer, x);
            ByteBufCodecs.VAR_INT.encode(buffer, y);
            ByteBufCodecs.VAR_INT.encode(buffer, z);
            ByteBufCodecs.VAR_INT.encode(buffer, color);
        }

        private static TerritoryMapPoiView decode(ByteBuf buffer) {
            return new TerritoryMapPoiView(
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

        public int chunkX() {
            return x >> 4;
        }

        public int chunkZ() {
            return z >> 4;
        }
    }

    public record TerritoryMapChunkView(
            int chunkX,
            int chunkZ,
            boolean explored,
            int terrainColor,
            int terrainHeight,
            String terrainBlockId,
            boolean terrainLoaded,
            List<Integer> terrainPixels,
            String relationshipId,
            String organizationName,
            String anchorName,
            String anchorId,
            int anchorChunkX,
            int anchorChunkZ,
            boolean anchorChunk,
            int tier,
            int influenceCount,
            boolean contested,
            int influenceStrength,
            boolean playerChunk,
            EmblemView emblem
    ) {
        public static final StreamCodec<ByteBuf, TerritoryMapChunkView> STREAM_CODEC =
                StreamCodec.ofMember(TerritoryMapChunkView::encode, TerritoryMapChunkView::decode);

        public static TerritoryMapChunkView empty(
                int chunkX,
                int chunkZ,
                boolean explored,
                int terrainColor,
                int terrainHeight,
                String terrainBlockId,
                boolean terrainLoaded,
                boolean playerChunk
        ) {
            return empty(chunkX, chunkZ, explored, terrainColor, terrainHeight, terrainBlockId, terrainLoaded, List.of(), playerChunk);
        }

        public static TerritoryMapChunkView empty(
                int chunkX,
                int chunkZ,
                boolean explored,
                int terrainColor,
                int terrainHeight,
                String terrainBlockId,
                boolean terrainLoaded,
                List<Integer> terrainPixels,
                boolean playerChunk
        ) {
            return new TerritoryMapChunkView(
                    chunkX, chunkZ, explored, terrainColor, terrainHeight, terrainBlockId, terrainLoaded, terrainPixels,
                    "NONE", "", "", "", 0, 0, false, 0, 0, false, 0, playerChunk, EmblemView.emptyView()
            );
        }

        private void encode(ByteBuf buffer) {
            ByteBufCodecs.VAR_INT.encode(buffer, chunkX);
            ByteBufCodecs.VAR_INT.encode(buffer, chunkZ);
            ByteBufCodecs.BOOL.encode(buffer, explored);
            ByteBufCodecs.VAR_INT.encode(buffer, terrainColor);
            ByteBufCodecs.VAR_INT.encode(buffer, terrainHeight);
            ByteBufCodecs.STRING_UTF8.encode(buffer, terrainBlockId);
            ByteBufCodecs.BOOL.encode(buffer, terrainLoaded);
            TERRITORY_MAP_SAMPLE_COLOR_LIST_CODEC.encode(buffer, terrainPixels);
            ByteBufCodecs.STRING_UTF8.encode(buffer, relationshipId);
            ByteBufCodecs.STRING_UTF8.encode(buffer, organizationName);
            ByteBufCodecs.STRING_UTF8.encode(buffer, anchorName);
            ByteBufCodecs.STRING_UTF8.encode(buffer, anchorId);
            ByteBufCodecs.VAR_INT.encode(buffer, anchorChunkX);
            ByteBufCodecs.VAR_INT.encode(buffer, anchorChunkZ);
            ByteBufCodecs.BOOL.encode(buffer, anchorChunk);
            ByteBufCodecs.VAR_INT.encode(buffer, tier);
            ByteBufCodecs.VAR_INT.encode(buffer, influenceCount);
            ByteBufCodecs.BOOL.encode(buffer, contested);
            ByteBufCodecs.VAR_INT.encode(buffer, influenceStrength);
            ByteBufCodecs.BOOL.encode(buffer, playerChunk);
            EmblemView.STREAM_CODEC.encode(buffer, emblem);
        }

        private static TerritoryMapChunkView decode(ByteBuf buffer) {
            return new TerritoryMapChunkView(
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    TERRITORY_MAP_SAMPLE_COLOR_LIST_CODEC.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    EmblemView.STREAM_CODEC.decode(buffer)
            );
        }
    }

}
