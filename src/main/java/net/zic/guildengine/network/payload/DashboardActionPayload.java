package net.zic.guildengine.network.payload;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.zic.guildengine.GuildEngine;

public record DashboardActionPayload(
        String action,
        String targetId,
        String value,
        String extraValue,
        boolean enabled
) implements CustomPacketPayload {

    public static final String ACCEPT_INVITATION = "accept_invitation";
    public static final String DECLINE_INVITATION = "decline_invitation";
    public static final String JOIN_OPEN_ORGANIZATION = "join_open_organization";
    public static final String INVITE_PLAYER = "invite_player";
    public static final String CANCEL_INVITATION = "cancel_invitation";
    public static final String KICK_MEMBER = "kick_member";
    public static final String SET_MEMBER_ROLE = "set_member_role";
    public static final String SET_ROLE_PERMISSION = "set_role_permission";
    public static final String SET_FRIENDLY_FIRE = "set_friendly_fire";
    public static final String SET_RECRUITMENT_MODE = "set_recruitment_mode";
    public static final String SET_MEMBER_LIMIT = "set_member_limit";
    public static final String LEAVE_ORGANIZATION = "leave_organization";
    public static final String DISBAND_ORGANIZATION = "disband_organization";
    public static final String CREATE_ORGANIZATION = "create_organization";
    public static final String RENAME_ORGANIZATION = "rename_organization";
    public static final String SET_LEADER_TITLE = "set_leader_title";
    public static final String SET_MOTTO = "set_motto";
    public static final String SEND_CHAT_MESSAGE = "send_chat_message";
    public static final String SET_CHAT_MESSAGE_PINNED = "set_chat_message_pinned";
    public static final String CREATE_ROLE = "create_role";
    public static final String RENAME_ROLE = "rename_role";
    public static final String DELETE_ROLE = "delete_role";
    public static final String PROPOSE_ALLIANCE = "propose_alliance";
    public static final String ACCEPT_ALLIANCE_REQUEST = "accept_alliance_request";
    public static final String DECLINE_ALLIANCE_REQUEST = "decline_alliance_request";
    public static final String CANCEL_ALLIANCE_REQUEST = "cancel_alliance_request";
    public static final String END_ALLIANCE = "end_alliance";
    public static final String UPGRADE_TERRITORY_ANCHOR = "upgrade_territory_anchor";
    public static final String RENAME_TERRITORY_ANCHOR = "rename_territory_anchor";
    public static final String SET_EMBLEM = "set_emblem";
    public static final String DEPOSIT_TREASURY_STACK = "deposit_treasury_stack";
    public static final String WITHDRAW_TREASURY_STACK = "withdraw_treasury_stack";
    public static final String UPGRADE_ORGANIZATION_TIER = "upgrade_organization_tier";
    public static final String REQUEST_TERRITORY_STANDARD = "request_territory_standard";
    public static final String CREATE_TERRITORY_WAYPOINT = "create_territory_waypoint";
    public static final String DELETE_TERRITORY_WAYPOINT = "delete_territory_waypoint";

    public static final Type<DashboardActionPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(
                    GuildEngine.MODID,
                    "dashboard_action"
            ));

    public static final StreamCodec<ByteBuf, DashboardActionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8,
                    DashboardActionPayload::action,

                    ByteBufCodecs.STRING_UTF8,
                    DashboardActionPayload::targetId,

                    ByteBufCodecs.STRING_UTF8,
                    DashboardActionPayload::value,

                    ByteBufCodecs.STRING_UTF8,
                    DashboardActionPayload::extraValue,

                    ByteBufCodecs.BOOL,
                    DashboardActionPayload::enabled,

                    DashboardActionPayload::new
            );

    private static DashboardActionPayload simple(
            String action,
            String targetId,
            String value,
            boolean enabled
    ) {
        return new DashboardActionPayload(action, targetId, value, "", enabled);
    }

    public static DashboardActionPayload acceptInvitation(String organizationId) {
        return simple(ACCEPT_INVITATION, organizationId, "", false);
    }

    public static DashboardActionPayload declineInvitation(String organizationId) {
        return simple(DECLINE_INVITATION, organizationId, "", false);
    }

    public static DashboardActionPayload joinOpenOrganization(String organizationId) {
        return simple(JOIN_OPEN_ORGANIZATION, organizationId, "", false);
    }

    public static DashboardActionPayload invitePlayer(String playerId) {
        return simple(INVITE_PLAYER, playerId, "", false);
    }

    public static DashboardActionPayload cancelInvitation(String playerId) {
        return simple(CANCEL_INVITATION, playerId, "", false);
    }

    public static DashboardActionPayload kickMember(String playerId) {
        return simple(KICK_MEMBER, playerId, "", false);
    }

    public static DashboardActionPayload setMemberRole(String playerId, String roleId) {
        return simple(SET_MEMBER_ROLE, playerId, roleId, false);
    }

    public static DashboardActionPayload setRolePermission(
            String roleId,
            String permissionId,
            boolean enabled
    ) {
        return simple(SET_ROLE_PERMISSION, roleId, permissionId, enabled);
    }

    public static DashboardActionPayload setFriendlyFire(boolean enabled) {
        return simple(SET_FRIENDLY_FIRE, "", "", enabled);
    }

    public static DashboardActionPayload setRecruitmentMode(String modeId) {
        return simple(SET_RECRUITMENT_MODE, "", modeId, false);
    }

    public static DashboardActionPayload setMemberLimit(int memberLimit) {
        return simple(
                SET_MEMBER_LIMIT,
                "",
                Integer.toString(memberLimit),
                false
        );
    }

    public static DashboardActionPayload leaveOrganization() {
        return simple(LEAVE_ORGANIZATION, "", "", false);
    }

    public static DashboardActionPayload disbandOrganization() {
        return simple(DISBAND_ORGANIZATION, "", "", false);
    }

    public static DashboardActionPayload createOrganization(String name, String motto, String presetId) {
        return createOrganization(name, motto, presetId, "");
    }

    public static DashboardActionPayload createOrganization(String name, String motto, String presetId, String emblemWire) {
        String extra = presetId == null ? "blank" : presetId;
        if (emblemWire != null && !emblemWire.isBlank()) {
            extra = extra + "\n" + emblemWire;
        }
        return new DashboardActionPayload(CREATE_ORGANIZATION, motto, name, extra, false);
    }

    public static DashboardActionPayload createOrganization(String name, String motto) {
        return createOrganization(name, motto, "blank");
    }

    public static DashboardActionPayload createOrganization(String name) {
        return createOrganization(name, "", "blank");
    }

    public static DashboardActionPayload renameOrganization(String name) {
        return simple(RENAME_ORGANIZATION, "", name, false);
    }

    public static DashboardActionPayload setLeaderTitle(String title) {
        return simple(SET_LEADER_TITLE, "", title, false);
    }

    public static DashboardActionPayload setMotto(String motto) {
        return simple(SET_MOTTO, "", motto, false);
    }

    public static DashboardActionPayload sendChatMessage(String message) {
        return simple(SEND_CHAT_MESSAGE, "", message, false);
    }

    public static DashboardActionPayload setChatMessagePinned(String messageId, boolean pinned) {
        return simple(SET_CHAT_MESSAGE_PINNED, messageId, "", pinned);
    }

    public static DashboardActionPayload createRole(String displayName) {
        return simple(CREATE_ROLE, "", displayName, false);
    }

    public static DashboardActionPayload renameRole(String roleId, String displayName) {
        return simple(RENAME_ROLE, roleId, displayName, false);
    }

    public static DashboardActionPayload deleteRole(String roleId) {
        return simple(DELETE_ROLE, roleId, "", false);
    }

    public static DashboardActionPayload proposeAlliance(String organizationId) {
        return simple(PROPOSE_ALLIANCE, organizationId, "", false);
    }

    public static DashboardActionPayload acceptAllianceRequest(String requestId) {
        return simple(ACCEPT_ALLIANCE_REQUEST, requestId, "", false);
    }

    public static DashboardActionPayload declineAllianceRequest(String requestId) {
        return simple(DECLINE_ALLIANCE_REQUEST, requestId, "", false);
    }

    public static DashboardActionPayload cancelAllianceRequest(String requestId) {
        return simple(CANCEL_ALLIANCE_REQUEST, requestId, "", false);
    }

    public static DashboardActionPayload endAlliance(String allianceId) {
        return simple(END_ALLIANCE, allianceId, "", false);
    }

    public static DashboardActionPayload upgradeTerritoryAnchor(String anchorId) {
        return simple(UPGRADE_TERRITORY_ANCHOR, anchorId, "", false);
    }

    public static DashboardActionPayload renameTerritoryAnchor(String anchorId, String displayName) {
        return simple(RENAME_TERRITORY_ANCHOR, anchorId, displayName, false);
    }

    public static DashboardActionPayload setEmblem(String encodedEmblem) {
        return simple(SET_EMBLEM, "", encodedEmblem, false);
    }

    public static DashboardActionPayload depositTreasuryStack(int inventorySlot, int amount) {
        return simple(
                DEPOSIT_TREASURY_STACK,
                Integer.toString(inventorySlot),
                Integer.toString(amount),
                false
        );
    }

    public static DashboardActionPayload depositTreasuryStack(int inventorySlot) {
        return depositTreasuryStack(inventorySlot, Integer.MAX_VALUE);
    }

    public static DashboardActionPayload withdrawTreasuryStack(int treasurySlot, int amount) {
        return simple(
                WITHDRAW_TREASURY_STACK,
                Integer.toString(treasurySlot),
                Integer.toString(amount),
                false
        );
    }

    public static DashboardActionPayload withdrawTreasuryStack(int treasurySlot) {
        return withdrawTreasuryStack(treasurySlot, Integer.MAX_VALUE);
    }

    public static DashboardActionPayload upgradeOrganizationTier() {
        return simple(UPGRADE_ORGANIZATION_TIER, "", "", false);
    }

    public static DashboardActionPayload requestTerritoryStandard() {
        return simple(REQUEST_TERRITORY_STANDARD, "", "", false);
    }

    public static DashboardActionPayload createTerritoryWaypoint(
            int blockX,
            int blockY,
            int blockZ,
            int mapCenterChunkX,
            int mapCenterChunkZ,
            int mapRadius
    ) {
        return simple(
                CREATE_TERRITORY_WAYPOINT,
                blockX + "," + blockY + "," + blockZ,
                mapCenterChunkX + "," + mapCenterChunkZ + "," + mapRadius,
                false
        );
    }

    public static DashboardActionPayload deleteTerritoryWaypoint(
            String waypointId,
            int mapCenterChunkX,
            int mapCenterChunkZ,
            int mapRadius
    ) {
        return simple(
                DELETE_TERRITORY_WAYPOINT,
                waypointId,
                mapCenterChunkX + "," + mapCenterChunkZ + "," + mapRadius,
                false
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}