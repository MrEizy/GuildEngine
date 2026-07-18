package net.zic.guildengine.network.handler;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.content.item.ModItems;
import net.zic.guildengine.features.alliance.AllianceManager;
import net.zic.guildengine.network.OrganizationDashboardSync;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationManager;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.OrganizationRole;
import net.zic.guildengine.organization.tier.OrganizationTierManager;
import net.zic.guildengine.features.territory.TerritoryManager;
import net.zic.guildengine.features.territory.map.TerritoryMapWaypointManager;
import net.zic.guildengine.features.treasury.TreasuryManager;
import net.zic.guildengine.util.GuildEngineGuardrails;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static net.zic.guildengine.network.handler.ServerPayloadSupport.tryParseUuid;
import static net.zic.guildengine.network.payload.DashboardActionPayload.requestTerritoryStandard;

public final class DashboardActionHandler {

    private DashboardActionHandler() {
    }

    public static void handleDashboardAction(
            DashboardActionPayload payload,
            IPayloadContext context
    ) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }

        if (isTerritoryWaypointAction(payload.action())) {
            handleTerritoryWaypointAction(player, payload);
            return;
        }

        MinecraftServer server = player.level().getServer();
        OrganizationManager manager = OrganizationManager.get(server);
        AllianceManager allianceManager = AllianceManager.get(server);
        TerritoryManager territoryManager = TerritoryManager.get(server);
        TreasuryManager treasuryManager = TreasuryManager.get(server);
        OrganizationTierManager tierManager = OrganizationTierManager.get(server);

        Set<UUID> affectedPlayers = new LinkedHashSet<>();
        collectAffectedPlayers(affectedPlayers, player, manager, payload);
        collectAllianceAffectedPlayers(affectedPlayers, player, manager, allianceManager, payload);

        switch (payload.action()) {
            case DashboardActionPayload.ACCEPT_INVITATION ->
                    OrganizationDashboardActions.acceptInvitation(player, manager, payload.targetId());

            case DashboardActionPayload.DECLINE_INVITATION ->
                    OrganizationDashboardActions.declineInvitation(player, manager, payload.targetId());

            case DashboardActionPayload.JOIN_OPEN_ORGANIZATION ->
                    OrganizationDashboardActions.joinOpenOrganization(player, manager, payload.targetId());

            case DashboardActionPayload.INVITE_PLAYER ->
                    OrganizationDashboardActions.invitePlayer(player, manager, payload.targetId());

            case DashboardActionPayload.CANCEL_INVITATION ->
                    OrganizationDashboardActions.cancelInvitation(player, manager, payload.targetId());

            case DashboardActionPayload.KICK_MEMBER ->
                    OrganizationDashboardActions.kickMember(player, manager, payload.targetId());

            case DashboardActionPayload.SET_MEMBER_ROLE ->
                    OrganizationDashboardActions.setMemberRole(player, manager, payload.targetId(), payload.value());

            case DashboardActionPayload.SET_ROLE_PERMISSION ->
                    OrganizationDashboardActions.setRolePermission(
                            player,
                            manager,
                            payload.targetId(),
                            payload.value(),
                            payload.enabled()
                    );

            case DashboardActionPayload.SET_FRIENDLY_FIRE ->
                    OrganizationDashboardActions.setFriendlyFire(player, manager, payload.enabled());

            case DashboardActionPayload.SET_RECRUITMENT_MODE ->
                    OrganizationDashboardActions.setRecruitmentMode(player, manager, payload.value());

            case DashboardActionPayload.SET_MEMBER_LIMIT ->
                    OrganizationDashboardActions.setMemberLimit(player, manager, payload.value());

            case DashboardActionPayload.LEAVE_ORGANIZATION ->
                    OrganizationDashboardActions.leaveOrganization(player, manager);

            case DashboardActionPayload.DISBAND_ORGANIZATION ->
                    OrganizationDashboardActions.disbandOrganization(player, manager);

            case DashboardActionPayload.CREATE_ORGANIZATION ->
                    OrganizationDashboardActions.createOrganization(player, manager, payload.value(), payload.targetId(), payload.extraValue());

            case DashboardActionPayload.RENAME_ORGANIZATION ->
                    OrganizationDashboardActions.renameOrganization(player, manager, payload.value());

            case DashboardActionPayload.SET_LEADER_TITLE ->
                    OrganizationDashboardActions.setLeaderTitle(player, manager, payload.value());

            case DashboardActionPayload.SET_MOTTO ->
                    OrganizationDashboardActions.setMotto(player, manager, payload.value());

            case DashboardActionPayload.SEND_CHAT_MESSAGE ->
                    OrganizationDashboardActions.sendChatMessage(player, manager, payload.value());

            case DashboardActionPayload.SET_CHAT_MESSAGE_PINNED ->
                    OrganizationDashboardActions.setChatMessagePinned(player, manager, payload.targetId(), payload.enabled());

            case DashboardActionPayload.CREATE_ROLE ->
                    OrganizationDashboardActions.createRole(player, manager, payload.value());

            case DashboardActionPayload.RENAME_ROLE ->
                    OrganizationDashboardActions.renameRole(player, manager, payload.targetId(), payload.value());

            case DashboardActionPayload.DELETE_ROLE ->
                    OrganizationDashboardActions.deleteRole(player, manager, payload.targetId());

            case DashboardActionPayload.PROPOSE_ALLIANCE ->
                    FeatureDashboardActions.proposeAlliance(player, allianceManager, payload.targetId());

            case DashboardActionPayload.ACCEPT_ALLIANCE_REQUEST ->
                    FeatureDashboardActions.acceptAllianceRequest(player, allianceManager, payload.targetId());

            case DashboardActionPayload.DECLINE_ALLIANCE_REQUEST ->
                    FeatureDashboardActions.declineAllianceRequest(player, allianceManager, payload.targetId());

            case DashboardActionPayload.CANCEL_ALLIANCE_REQUEST ->
                    FeatureDashboardActions.cancelAllianceRequest(player, allianceManager, payload.targetId());

            case DashboardActionPayload.END_ALLIANCE ->
                    FeatureDashboardActions.endAlliance(player, allianceManager, payload.targetId());

            case DashboardActionPayload.UPGRADE_TERRITORY_ANCHOR ->
                    FeatureDashboardActions.upgradeTerritoryAnchor(player, territoryManager, payload.targetId());

            case DashboardActionPayload.RENAME_TERRITORY_ANCHOR ->
                    FeatureDashboardActions.renameTerritoryAnchor(player, territoryManager, payload.targetId(), payload.value());

            case DashboardActionPayload.SET_EMBLEM ->
                    OrganizationDashboardActions.setEmblem(player, manager, payload.value());

            case DashboardActionPayload.DEPOSIT_TREASURY_STACK ->
                    FeatureDashboardActions.depositTreasuryStack(player, treasuryManager, payload.targetId(), payload.value());

            case DashboardActionPayload.WITHDRAW_TREASURY_STACK ->
                    FeatureDashboardActions.withdrawTreasuryStack(player, treasuryManager, payload.targetId(), payload.value());

            case DashboardActionPayload.UPGRADE_ORGANIZATION_TIER ->
                    FeatureDashboardActions.upgradeOrganizationTier(player, tierManager);

            case DashboardActionPayload.REQUEST_TERRITORY_STANDARD ->
                    requestTerritoryStandard(player, manager);

            default -> player.sendSystemMessage(
                    Component.translatable("message.guildengine.dashboard.unknown_action")
            );
        }

        collectAffectedPlayers(affectedPlayers, player, manager, payload);
        collectAllianceAffectedPlayers(affectedPlayers, player, manager, allianceManager, payload);
        OrganizationDashboardSync.silentlyRefreshOnlinePlayers(server, affectedPlayers);
    }

    private static boolean isTerritoryWaypointAction(String action) {
        return DashboardActionPayload.CREATE_TERRITORY_WAYPOINT.equals(action)
                || DashboardActionPayload.DELETE_TERRITORY_WAYPOINT.equals(action);
    }

    private static void handleTerritoryWaypointAction(
            ServerPlayer player,
            DashboardActionPayload payload
    ) {
        if (!Config.ENABLE_TERRITORY.get()
                || !DashboardRequestLimiter.allow(
                player,
                DashboardRequestLimiter.RequestKind.TERRITORY_WAYPOINT
        )) {
            return;
        }

        int[] mapWindow = parseIntegers(payload.value(), 3);
        if (mapWindow == null) {
            player.sendSystemMessage(Component.translatable(
                    "message.guildengine.dashboard.unknown_action"
            ));
            return;
        }

        TerritoryMapWaypointManager waypointManager =
                TerritoryMapWaypointManager.get(player.level().getServer());

        switch (payload.action()) {
            case DashboardActionPayload.CREATE_TERRITORY_WAYPOINT ->
                    createTerritoryWaypoint(player, waypointManager, payload.targetId());

            case DashboardActionPayload.DELETE_TERRITORY_WAYPOINT ->
                    deleteTerritoryWaypoint(player, waypointManager, payload.targetId());

            default -> {
                return;
            }
        }

        OrganizationDashboardSync.silentlyRefreshTerritoryMap(
                player,
                net.zic.guildengine.features.territory.TerritoryManager.dimensionId(player.level()),
                mapWindow[0],
                mapWindow[1],
                GuildEngineGuardrails.clampTerritoryMapRadius(mapWindow[2]),
                0L
        );
    }

    private static void createTerritoryWaypoint(
            ServerPlayer player,
            TerritoryMapWaypointManager manager,
            String encodedPosition
    ) {
        int[] position = parseIntegers(encodedPosition, 3);
        if (position == null) {
            player.sendSystemMessage(Component.translatable(
                    "message.guildengine.dashboard.unknown_action"
            ));
            return;
        }

        TerritoryMapWaypointManager.CreateStatus status = manager.create(
                player,
                new BlockPos(position[0], position[1], position[2])
        );

        switch (status) {
            case SUCCESS -> player.sendSystemMessage(Component.translatable(
                    "message.guildengine.territory.waypoint.created"
            ));

            case LIMIT_REACHED -> player.sendSystemMessage(Component.translatable(
                    "message.guildengine.territory.waypoint.limit",
                    TerritoryMapWaypointManager.MAX_WAYPOINTS_PER_PLAYER
            ));

            case ALREADY_EXISTS -> player.sendSystemMessage(Component.translatable(
                    "message.guildengine.territory.waypoint.already_exists"
            ));
        }
    }

    private static void deleteTerritoryWaypoint(
            ServerPlayer player,
            TerritoryMapWaypointManager manager,
            String waypointId
    ) {
        UUID id;

        try {
            id = UUID.fromString(waypointId);
        } catch (IllegalArgumentException exception) {
            player.sendSystemMessage(Component.translatable(
                    "message.guildengine.territory.waypoint.not_found"
            ));
            return;
        }

        switch (manager.remove(player, id)) {
            case SUCCESS -> player.sendSystemMessage(Component.translatable(
                    "message.guildengine.territory.waypoint.deleted"
            ));

            case NOT_FOUND -> player.sendSystemMessage(Component.translatable(
                    "message.guildengine.territory.waypoint.not_found"
            ));

            case NOT_OWNED -> player.sendSystemMessage(Component.translatable(
                    "message.guildengine.territory.waypoint.not_owned"
            ));
        }
    }

    private static int[] parseIntegers(String encoded, int expectedCount) {
        if (encoded == null) {
            return null;
        }

        String[] parts = encoded.split(",", -1);
        if (parts.length != expectedCount) {
            return null;
        }

        int[] values = new int[expectedCount];

        try {
            for (int index = 0; index < expectedCount; index++) {
                values[index] = Integer.parseInt(parts[index]);
            }
        } catch (NumberFormatException exception) {
            return null;
        }

        return values;
    }

    private static void collectAllianceAffectedPlayers(
            Set<UUID> targets,
            ServerPlayer actor,
            OrganizationManager organizationManager,
            AllianceManager allianceManager,
            DashboardActionPayload action
    ) {
        Optional<Organization> actorOrganization =
                organizationManager.findOrganizationForPlayer(actor.getUUID());

        if (actorOrganization.isEmpty()) {
            return;
        }

        Organization organization = actorOrganization.get();
        UUID targetId = tryParseUuid(action.targetId());

        switch (action.action()) {
            case DashboardActionPayload.PROPOSE_ALLIANCE -> {
                if (targetId != null) {
                    addOrganizationMembersById(targets, organizationManager, targetId);
                }
            }

            case DashboardActionPayload.ACCEPT_ALLIANCE_REQUEST,
                 DashboardActionPayload.DECLINE_ALLIANCE_REQUEST,
                 DashboardActionPayload.CANCEL_ALLIANCE_REQUEST -> {
                if (targetId != null) {
                    allianceManager.findRequest(targetId).ifPresent(request -> {
                        addOrganizationMembersById(
                                targets,
                                organizationManager,
                                request.senderOrganizationId()
                        );
                        addOrganizationMembersById(
                                targets,
                                organizationManager,
                                request.targetOrganizationId()
                        );
                    });
                }
            }

            case DashboardActionPayload.END_ALLIANCE -> {
                if (targetId != null) {
                    allianceManager.findAlliance(targetId).ifPresent(alliance -> {
                        addOrganizationMembersById(
                                targets,
                                organizationManager,
                                alliance.firstOrganizationId()
                        );
                        addOrganizationMembersById(
                                targets,
                                organizationManager,
                                alliance.secondOrganizationId()
                        );
                    });
                }
            }

            case DashboardActionPayload.RENAME_ORGANIZATION,
                 DashboardActionPayload.DISBAND_ORGANIZATION -> {
                for (UUID relatedId : allianceManager.relatedOrganizationIds(organization.id())) {
                    addOrganizationMembersById(targets, organizationManager, relatedId);
                }
            }

            default -> {
            }
        }
    }

    private static void addOrganizationMembersById(
            Set<UUID> targets,
            OrganizationManager manager,
            UUID organizationId
    ) {
        manager.findOrganizationById(organizationId).ifPresent(organization ->
                OrganizationDashboardSync.addOrganizationMembers(targets, organization)
        );
    }

    private static void collectAffectedPlayers(
            Set<UUID> targets,
            ServerPlayer actor,
            OrganizationManager manager,
            DashboardActionPayload action
    ) {
        targets.add(actor.getUUID());

        manager.findOrganizationForPlayer(actor.getUUID())
                .ifPresent(organization ->
                        OrganizationDashboardSync.addOrganizationMembers(targets, organization)
                );

        UUID targetId = tryParseUuid(action.targetId());

        if (targetId == null) {
            return;
        }

        switch (action.action()) {
            case DashboardActionPayload.ACCEPT_INVITATION,
                 DashboardActionPayload.DECLINE_INVITATION,
                 DashboardActionPayload.JOIN_OPEN_ORGANIZATION ->
                    manager.findOrganizationById(targetId)
                            .ifPresent(organization ->
                                    OrganizationDashboardSync.addOrganizationMembers(
                                            targets,
                                            organization
                                    )
                            );

            case DashboardActionPayload.INVITE_PLAYER,
                 DashboardActionPayload.CANCEL_INVITATION,
                 DashboardActionPayload.KICK_MEMBER,
                 DashboardActionPayload.SET_MEMBER_ROLE ->
                    targets.add(targetId);

            default -> {
            }
        }
    }

    private static void requestTerritoryStandard(
            ServerPlayer player,
            OrganizationManager manager
    ) {
        Optional<Organization> organization = manager.findOrganizationForPlayer(player.getUUID());

        if (organization.isEmpty()) {
            player.sendSystemMessage(Component.translatable(
                    "message.guildengine.territory.standard.no_organization"
            ));
            return;
        }

        OrganizationRole role = organization.get().getMemberRole(player.getUUID());

        if (role == null || !role.hasPermission(OrganizationPermission.CLAIM_TERRITORY)) {
            player.sendSystemMessage(Component.translatable(
                    "message.guildengine.territory.standard.no_permission"
            ));
            return;
        }

        if (player.getInventory().countItem(ModItems.ORGANIZATION_FLAG.get()) > 0) {
            player.sendSystemMessage(Component.translatable(
                    "message.guildengine.territory.standard.already_have"
            ));
            return;
        }

        ItemStack stack = new ItemStack(ModItems.ORGANIZATION_FLAG.get());

        if (!player.addItem(stack)) {
            player.drop(stack, false);
        }

        player.sendSystemMessage(Component.translatable(
                "message.guildengine.territory.standard.received"
        ));
    }

}
