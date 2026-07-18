package net.zic.guildengine.network.payload.dashboard;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.features.activity.OrganizationActivityLogEntry;
import net.zic.guildengine.api.territory.TerritoryApi;
import net.zic.guildengine.api.territory.TerritoryInfluenceContext;
import net.zic.guildengine.api.territory.TerritoryMapTerrainSample;
import net.zic.guildengine.features.chat.OrganizationChatMessage;
import net.zic.guildengine.features.mission.MissionObjective;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.ActivityLogView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.EmblemView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TerritoryMapChunkView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TreasuryCategoryView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TreasuryStackView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TierView;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationInvitation;
import net.zic.guildengine.organization.OrganizationManager;
import net.zic.guildengine.organization.OrganizationMember;
import net.zic.guildengine.organization.OrganizationRole;
import net.zic.guildengine.organization.tier.OrganizationTierCatalog;
import net.zic.guildengine.organization.tier.OrganizationTierDefinition;
import net.zic.guildengine.features.territory.TerritoryManager;
import net.zic.guildengine.features.territory.map.TerritoryMapExplorationManager;
import net.zic.guildengine.features.treasury.TreasuryCategoryCatalog;
import net.zic.guildengine.features.treasury.TreasuryCategoryDefinition;
import net.zic.guildengine.util.GuildEngineProfiler;
import net.zic.guildengine.util.GuildEngineGuardrails;
import net.zic.guildengine.util.PlayerInventorySlots;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.zic.guildengine.network.payload.OrganizationDashboardPayload.FEATURE_ALLIANCES;
import static net.zic.guildengine.network.payload.OrganizationDashboardPayload.FEATURE_CHAT;
import static net.zic.guildengine.network.payload.OrganizationDashboardPayload.FEATURE_EMBLEMS;
import static net.zic.guildengine.network.payload.OrganizationDashboardPayload.FEATURE_MISSIONS;
import static net.zic.guildengine.network.payload.OrganizationDashboardPayload.FEATURE_TERRITORY;
import static net.zic.guildengine.network.payload.OrganizationDashboardPayload.FEATURE_TREASURY;

public final class DashboardPayloadViews {

    private DashboardPayloadViews() {
    }

    public static List<ActivityLogView> recentActivityLog(Organization organization) {
        List<OrganizationActivityLogEntry> entries = organization.activityLog();
        int start = Math.max(0, entries.size() - GuildEngineGuardrails.activityDashboardLimit());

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

    public static TierView tierView(OrganizationTierDefinition tier) {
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

    public static String resolvePlayerName(MinecraftServer server, OrganizationMember member) {
        ServerPlayer online = server.getPlayerList().getPlayer(member.playerId());

        if (online != null) {
            return online.getName().getString();
        }

        if (!member.lastKnownName().isBlank()) {
            return member.lastKnownName();
        }

        return "";
    }

    public static String resolveInvitationName(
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

    public static String resolveMissionRoleName(Organization organization, String roleId) {
        if (roleId == null || roleId.isBlank()) {
            return "";
        }
        OrganizationRole role = organization.getRole(roleId);
        return role == null ? roleId : role.displayName();
    }

    public static String resolveMissionMemberName(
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

    public static String objectiveDetail(MissionObjective objective) {
        return switch (objective.type()) {
            case FREEFORM -> "";
            case KILL_ENTITY, GATHER_ITEM, DELIVER_ITEM -> objective.targetId();
            case VISIT_LOCATION -> objective.locationX() + ", "
                    + objective.locationY() + ", "
                    + objective.locationZ()
                    + "  r=" + objective.locationRadius();
        };
    }

    public static List<TreasuryCategoryView> createTreasuryCategoryViews() {
        return TreasuryCategoryCatalog.categories().stream()
                .map(DashboardPayloadViews::toTreasuryCategoryView)
                .toList();
    }

    public static TreasuryCategoryView toTreasuryCategoryView(TreasuryCategoryDefinition definition) {
        return new TreasuryCategoryView(definition.id(), definition.displayName());
    }

    public static List<TreasuryStackView> createInventoryStackViews(ServerPlayer player) {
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

    public static String resolveChatRoleName(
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

    public static List<TerritoryMapChunkView> createTerritoryMap(
            ServerPlayer player,
            ServerLevel serverLevel,
            TerritoryManager territoryManager,
            OrganizationManager manager,
            TerritoryMapExplorationManager explorationManager,
            int centerChunkX,
            int centerChunkZ,
            int radius
    ) {
        List<TerritoryMapChunkView> cells = new ArrayList<>();
        Map<UUID, EmblemView> emblemCache = new HashMap<>();
        String dimensionId = TerritoryManager.dimensionId(serverLevel);
        String playerDimensionId = TerritoryManager.dimensionId(player.level());
        TerritoryManager.InfluenceQuery influenceQuery =
                territoryManager.createInfluenceQuery(serverLevel, player.getUUID());
        int sampleY = Math.max(serverLevel.getMinY(), Math.min(serverLevel.getMaxY() - 1, player.blockPosition().getY()));
        int playerChunkX = player.blockPosition().getX() >> 4;
        int playerChunkZ = player.blockPosition().getZ() >> 4;

        for (int relativeZ = -radius; relativeZ <= radius; relativeZ++) {
            for (int relativeX = -radius; relativeX <= radius; relativeX++) {
                int chunkX = centerChunkX + relativeX;
                int chunkZ = centerChunkZ + relativeZ;
                boolean explored = explorationManager.isExplored(player, dimensionId, chunkX, chunkZ);
                boolean playerChunk = dimensionId.equals(playerDimensionId)
                        && chunkX == playerChunkX
                        && chunkZ == playerChunkZ;
                TerritoryMapTerrainSample terrain = explored
                        ? TerritoryApi.sampleTerrainForMap(
                                serverLevel,
                                chunkX,
                                chunkZ,
                                mapSamplesPerChunk(radius)
                        )
                        : TerritoryMapTerrainSample.unloaded();

                List<TerritoryInfluenceContext> influences = influenceQuery.findInfluencesAt(
                        new BlockPos(chunkX << 4, sampleY, chunkZ << 4)
                );

                if (influences.isEmpty()) {
                    cells.add(TerritoryMapChunkView.empty(
                            chunkX,
                            chunkZ,
                            explored,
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
                        explored,
                        terrain.argbColor(),
                        terrain.height(),
                        terrain.surfaceBlockId(),
                        terrain.loaded(),
                        terrain.pixelColors(),
                        context.viewerRelationship().name(),
                        context.organizationName(),
                        context.anchorName(),
                        context.anchorId().toString(),
                        anchorChunkX,
                        anchorChunkZ,
                        chunkX == anchorChunkX && chunkZ == anchorChunkZ,
                        context.tier(),
                        influences.size(),
                        influences.stream().map(TerritoryInfluenceContext::organizationId).distinct().count() > 1L,
                        influenceStrength(chunkX, chunkZ, anchorChunkX, anchorChunkZ, context.radiusChunks()),
                        playerChunk,
                        controllingEmblem
                ));
            }
        }

        return List.copyOf(cells);
    }

    public static List<TerritoryMapChunkView> createProfiledTerritoryMap(
            ServerPlayer player,
            ServerLevel serverLevel,
            TerritoryManager territoryManager,
            OrganizationManager manager,
            TerritoryMapExplorationManager explorationManager,
            int centerChunkX,
            int centerChunkZ,
            int radius
    ) {
        return GuildEngineProfiler.measure(
                "territory_map_payload",
                () -> createTerritoryMap(
                        player,
                        serverLevel,
                        territoryManager,
                        manager,
                        explorationManager,
                        centerChunkX,
                        centerChunkZ,
                        radius
                )
        );
    }

    public static int createFeatureFlags() {
        int flags = 0;

        if (Config.ENABLE_CHAT.get()) flags |= FEATURE_CHAT;
        if (Config.ENABLE_TREASURY.get()) flags |= FEATURE_TREASURY;
        if (Config.ENABLE_MISSIONS.get()) flags |= FEATURE_MISSIONS;
        if (Config.ENABLE_TERRITORY.get()) flags |= FEATURE_TERRITORY;
        if (Config.ENABLE_ALLIANCES.get()) flags |= FEATURE_ALLIANCES;
        if (Config.ENABLE_EMBLEMS.get()) flags |= FEATURE_EMBLEMS;

        return flags;
    }

    private static int influenceStrength(
            int chunkX,
            int chunkZ,
            int anchorChunkX,
            int anchorChunkZ,
            int radius
    ) {
        int acceptedRadius = Math.max(0, radius);
        int distance = Math.max(
                Math.abs(chunkX - anchorChunkX),
                Math.abs(chunkZ - anchorChunkZ)
        );
        if (acceptedRadius == 0) {
            return distance == 0 ? 1000 : 0;
        }
        double normalized = 1.0D - distance / (acceptedRadius + 1.0D);
        return Math.max(0, Math.min(1000, (int) Math.round(normalized * 1000.0D)));
    }

    private static int mapSamplesPerChunk(int radius) {
        if (radius <= 6) {
            return GuildEngineGuardrails.territoryMapSamplesPerChunk(16);
        }
        if (radius <= 12) {
            return GuildEngineGuardrails.territoryMapSamplesPerChunk(8);
        }
        if (radius <= 22) {
            return GuildEngineGuardrails.territoryMapSamplesPerChunk(4);
        }
        return GuildEngineGuardrails.territoryMapSamplesPerChunk(2);
    }
}
