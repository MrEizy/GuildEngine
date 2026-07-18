package net.zic.guildengine.network.payload.dashboard;

import net.zic.guildengine.config.Config;
import net.zic.guildengine.features.emblem.OrganizationEmblem;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.ActivityLogView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.AllianceCandidateView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.AllianceRequestView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.AllianceView;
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
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TerritoryMapPoiView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TerritoryMapWaypointView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TreasuryCategoryView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TreasuryStackView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TierView;
import net.zic.guildengine.organization.RecruitmentMode;
import net.zic.guildengine.features.territory.TerritoryManager;
import net.zic.guildengine.util.GuildEngineGuardrails;
import net.zic.guildengine.util.PlayerInventorySlots;

import java.util.List;

public final class DashboardPayloadDraft {

    public String organizationName = "";
    public String leaderTitle = Config.LEADER_TITLE.get();
    public String motto = "";
    public OrganizationEmblem emblem = OrganizationEmblem.defaultEmblem();
    public String viewerRoleId = "";
    public int memberCount = 0;
    public int maximumMembers = Config.MAX_MEMBERS.get();
    public int viewerPermissionFlags = 0;
    public boolean friendlyFire = Config.DEFAULT_FRIENDLY_FIRE.get();
    public String recruitmentModeId = RecruitmentMode.INVITE_ONLY.id();
    public TierView organizationTier = TierView.empty();
    public boolean hasNextOrganizationTier = false;
    public TierView nextOrganizationTier = TierView.empty();
    public int organizationTierCount = 0;
    public int maximumTerritoryFlags = Config.MAX_FLAGS_PER_ORGANIZATION.get();

    public List<MemberView> members = List.of();
    public List<ReceivedInvitationView> receivedInvitations = List.of();
    public List<OpenOrganizationView> openOrganizations = List.of();
    public List<OutgoingInvitationView> outgoingInvitations = List.of();
    public List<RecruitablePlayerView> recruitablePlayers = List.of();
    public List<RoleView> roles = List.of();
    public List<ChatMessageView> chatMessages = List.of();
    public List<ActivityLogView> activityLog = List.of();
    public int treasuryCapacity = 0;
    public boolean viewerCanViewTreasury = false;
    public boolean viewerCanDepositTreasury = false;
    public boolean viewerCanWithdrawTreasury = false;
    public List<TreasuryCategoryView> treasuryCategories = DashboardPayloadViews.createTreasuryCategoryViews();
    public List<TreasuryStackView> treasuryStacks = List.of();
    public int inventoryCapacity = PlayerInventorySlots.MAIN_INVENTORY_SIZE;
    public List<TreasuryStackView> inventoryStacks = List.of();
    public List<MissionView> missions = List.of();
    public List<AllianceView> alliances = List.of();
    public List<AllianceRequestView> incomingAllianceRequests = List.of();
    public List<AllianceRequestView> outgoingAllianceRequests = List.of();
    public List<AllianceCandidateView> allianceCandidates = List.of();
    public List<TerritoryAnchorView> territoryAnchors = List.of();
    public boolean hasCurrentTerritoryInfluence = false;
    public TerritoryInfluenceView currentTerritoryInfluence = TerritoryInfluenceView.empty();
    public boolean territoryMapIncluded = false;
    public String territoryMapDimensionId;
    public int territoryMapCenterChunkX;
    public int territoryMapCenterChunkZ;
    public int territoryMapRadius;
    public int territoryMapMaximumRadius;
    public int territoryMapRefreshCooldownMillis;
    public long territoryMapRequestId;
    public List<String> territoryMapAvailableDimensions = List.of();
    public String territoryMapPlayerDimensionId;
    public int territoryMapPlayerBlockX;
    public int territoryMapPlayerBlockZ;
    public int territoryMapPlayerYaw;
    public List<TerritoryMapWaypointView> territoryMapWaypoints = List.of();
    public List<TerritoryMapPoiView> territoryMapPois = List.of();
    public List<TerritoryMapChunkView> territoryMapChunks = List.of();

    public DashboardPayloadDraft(DashboardPayloadRequest request) {
        this.territoryMapDimensionId = request.mapDimensionId();
        this.territoryMapCenterChunkX = request.mapCenterChunkX();
        this.territoryMapCenterChunkZ = request.mapCenterChunkZ();
        this.territoryMapRadius = request.mapRadius();
        this.territoryMapMaximumRadius = GuildEngineGuardrails.territoryMapRadiusLimit();
        this.territoryMapRefreshCooldownMillis = Config.TERRITORY_MAP_REFRESH_COOLDOWN_MS.get();
        this.territoryMapRequestId = request.mapRequestId();
        this.territoryMapPlayerDimensionId = TerritoryManager.dimensionId(request.player().level());
        this.territoryMapPlayerBlockX = request.player().blockPosition().getX();
        this.territoryMapPlayerBlockZ = request.player().blockPosition().getZ();
        this.territoryMapPlayerYaw = Math.round(request.player().getYRot());
        this.territoryMapIncluded = request.includeTerritoryMap();
    }

    public OrganizationDashboardPayload toPayload(DashboardPayloadContext context) {
        DashboardPayloadRequest request = context.request();

        return new OrganizationDashboardPayload(
                request.openScreen(),
                request.panelId(),
                Config.ORGANIZATION_SINGULAR.get(),
                Config.ORGANIZATION_PLURAL.get(),
                leaderTitle,
                motto,
                context.organization().isPresent(),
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
                DashboardPayloadViews.createFeatureFlags(),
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
                territoryMapIncluded,
                territoryMapDimensionId,
                territoryMapCenterChunkX,
                territoryMapCenterChunkZ,
                territoryMapRadius,
                territoryMapMaximumRadius,
                territoryMapRefreshCooldownMillis,
                territoryMapRequestId,
                territoryMapAvailableDimensions,
                territoryMapPlayerDimensionId,
                territoryMapPlayerBlockX,
                territoryMapPlayerBlockZ,
                territoryMapPlayerYaw,
                territoryMapWaypoints,
                territoryMapPois,
                territoryMapChunks
        );
    }
}
