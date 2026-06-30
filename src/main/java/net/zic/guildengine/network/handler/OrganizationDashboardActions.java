package net.zic.guildengine.network.handler;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.content.item.custom.OrganizationTokenItem;
import net.zic.guildengine.features.chat.OrganizationChatService;
import net.zic.guildengine.features.emblem.OrganizationEmblem;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationManager;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.RecruitmentMode;

import java.util.Optional;
import java.util.UUID;

import static net.zic.guildengine.network.handler.ServerPayloadSupport.notice;
import static net.zic.guildengine.network.handler.ServerPayloadSupport.parseUuid;
import static net.zic.guildengine.network.handler.ServerPayloadSupport.singular;

public final class OrganizationDashboardActions {

    private OrganizationDashboardActions() {
    }

    public static void setEmblem(
            ServerPlayer sender,
            OrganizationManager manager,
            String encodedEmblem
    ) {
        Optional<OrganizationEmblem> parsed = OrganizationEmblem.fromWire(encodedEmblem);

        if (parsed.isEmpty()) {
            notice(sender, "message.guildengine.emblem.invalid");
            return;
        }

        switch (manager.setEmblem(sender.getUUID(), parsed.get())) {
            case SUCCESS -> {
                refreshOnlineMemberTokens(sender, manager);
                notice(sender, "message.guildengine.emblem.updated");
            }
            case FEATURE_DISABLED -> notice(sender, "message.guildengine.emblem.disabled");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.emblem.no_permission");
            case NO_CHANGE -> notice(sender, "message.guildengine.emblem.no_change");
        }
    }

    private static void refreshOnlineMemberTokens(
            ServerPlayer sender,
            OrganizationManager manager
    ) {
        manager.findOrganizationForPlayer(sender.getUUID()).ifPresent(organization -> {
            for (net.zic.guildengine.organization.OrganizationMember member : organization.members()) {
                ServerPlayer online = sender.level().getServer().getPlayerList().getPlayer(member.playerId());

                if (online != null) {
                    OrganizationTokenItem.refreshExistingTokens(online, organization);
                }
            }
        });
    }


    public static void issueOrganizationToken(
            ServerPlayer sender,
            OrganizationManager manager
    ) {
        if (!Config.ENABLE_EMBLEMS.get()) {
            notice(sender, "message.guildengine.emblem.disabled");
            return;
        }

        Optional<Organization> organization =
                manager.findOrganizationForPlayer(sender.getUUID());

        if (organization.isEmpty()) {
            notice(sender, "message.guildengine.not_in_organization", singular());
            return;
        }

        Organization resolved = organization.get();
        ItemStack token = OrganizationTokenItem.createFor(
                resolved,
                sender.getUUID(),
                sender.getName().getString()
        );

        for (int slot = 0; slot < sender.getInventory().getContainerSize(); slot++) {
            ItemStack carried = sender.getInventory().getItem(slot);

            if (carried.getItem() instanceof OrganizationTokenItem
                    && OrganizationTokenItem.isBoundTo(carried, sender.getUUID())) {
                sender.getInventory().setItem(slot, token);
                notice(sender, "message.guildengine.organization_token.refreshed");
                return;
            }
        }

        if (!sender.getInventory().add(token)) {
            sender.drop(token, false);
        }

        notice(sender, "message.guildengine.organization_token.issued");
    }

    public static void acceptInvitation(
            ServerPlayer player,
            OrganizationManager manager,
            String organizationId
    ) {
        UUID id = parseUuid(player, organizationId);

        if (id == null) {
            return;
        }

        OrganizationManager.AcceptStatus status =
                manager.acceptInvitation(
                        player.getUUID(),
                        player.getName().getString(),
                        id
                );

        switch (status) {
            case SUCCESS -> notice(player, "message.guildengine.invitation.accepted");
            case ORGANIZATION_NOT_FOUND -> notice(player, "message.guildengine.organization.not_found");
            case NOT_INVITED -> notice(player, "message.guildengine.invitation.unavailable");
            case ORGANIZATION_FULL -> notice(player, "message.guildengine.organization.target_full", singular());
            case ALREADY_IN_ORGANIZATION -> notice(player, "message.guildengine.organization.already_member", singular());
        }
    }

    public static void declineInvitation(
            ServerPlayer player,
            OrganizationManager manager,
            String organizationId
    ) {
        UUID id = parseUuid(player, organizationId);

        if (id == null) {
            return;
        }

        OrganizationManager.DeclineStatus status =
                manager.declineInvitation(player.getUUID(), id);

        switch (status) {
            case SUCCESS -> notice(player, "message.guildengine.invitation.declined");
            case ORGANIZATION_NOT_FOUND -> notice(player, "message.guildengine.organization.not_found");
            case NOT_INVITED -> notice(player, "message.guildengine.invitation.unavailable");
        }
    }

    public static void joinOpenOrganization(
            ServerPlayer player,
            OrganizationManager manager,
            String organizationId
    ) {
        UUID id = parseUuid(player, organizationId);

        if (id == null) {
            return;
        }

        OrganizationManager.JoinStatus status =
                manager.joinOpenOrganization(
                        player.getUUID(),
                        player.getName().getString(),
                        id
                );

        switch (status) {
            case SUCCESS -> notice(player, "message.guildengine.organization.joined", singular());
            case ORGANIZATION_NOT_FOUND -> notice(player, "message.guildengine.organization.not_found");
            case NOT_OPEN -> notice(player, "message.guildengine.organization.not_open", singular());
            case ORGANIZATION_FULL -> notice(player, "message.guildengine.organization.target_full", singular());
            case ALREADY_IN_ORGANIZATION -> notice(player, "message.guildengine.organization.already_member", singular());
        }
    }

    public static void invitePlayer(
            ServerPlayer sender,
            OrganizationManager manager,
            String playerId
    ) {
        UUID id = parseUuid(sender, playerId);

        if (id == null) {
            return;
        }

        ServerPlayer target =
                sender.level().getServer().getPlayerList().getPlayer(id);

        if (target == null) {
            notice(sender, "message.guildengine.player.not_online");
            return;
        }

        OrganizationManager.InviteStatus status =
                manager.inviteMember(
                        sender.getUUID(),
                        target.getUUID(),
                        target.getName().getString()
                );

        switch (status) {
            case SUCCESS -> {
                notice(sender, "message.guildengine.invitation.sent", target.getName().getString());
                notice(target, "message.guildengine.invitation.received", singular());
            }
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.invitation.no_invite_permission");
            case TARGET_ALREADY_IN_ORGANIZATION -> notice(sender, "message.guildengine.member.already_in_organization", singular());
            case ORGANIZATION_FULL -> notice(sender, "message.guildengine.organization.own_full", singular());
            case INVITATION_LIMIT_REACHED -> notice(sender, "message.guildengine.invitation.limit_reached");
            case ALREADY_INVITED -> notice(sender, "message.guildengine.invitation.already_pending");
            case RECRUITMENT_CLOSED -> notice(sender, "message.guildengine.organization.recruitment_closed", singular());
        }
    }

    public static void cancelInvitation(
            ServerPlayer sender,
            OrganizationManager manager,
            String playerId
    ) {
        UUID id = parseUuid(sender, playerId);

        if (id == null) {
            return;
        }

        OrganizationManager.CancelInviteStatus status =
                manager.cancelInvitation(sender.getUUID(), id);

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.invitation.cancelled");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.invitation.no_manage_permission");
            case INVITATION_NOT_FOUND -> notice(sender, "message.guildengine.invitation.not_found");
        }
    }

    public static void kickMember(
            ServerPlayer sender,
            OrganizationManager manager,
            String playerId
    ) {
        UUID id = parseUuid(sender, playerId);

        if (id == null) {
            return;
        }

        OrganizationManager.KickStatus status =
                manager.kickMember(sender.getUUID(), id);

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.member.removed");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.member.no_remove_permission");
            case CANNOT_KICK_OWNER -> notice(sender, "message.guildengine.member.cannot_remove_owner");
            case TARGET_NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.member.not_a_member");
        }
    }

    public static void setMemberRole(
            ServerPlayer sender,
            OrganizationManager manager,
            String playerId,
            String roleId
    ) {
        UUID id = parseUuid(sender, playerId);

        if (id == null) {
            return;
        }

        OrganizationManager.RoleChangeStatus status =
                manager.changeMemberRole(sender.getUUID(), id, roleId);

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.member.role_updated");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.role.no_manage_permission");
            case CANNOT_CHANGE_OWNER -> notice(sender, "message.guildengine.role.cannot_change_owner");
            case TARGET_NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.member.not_a_member");
            case INVALID_ROLE -> notice(sender, "message.guildengine.role.invalid");
            case NO_CHANGE -> notice(sender, "message.guildengine.role.member_no_change");
        }
    }

    public static void setRolePermission(
            ServerPlayer sender,
            OrganizationManager manager,
            String roleId,
            String permissionId,
            boolean enabled
    ) {
        OrganizationPermission permission;

        try {
            permission = OrganizationPermission.fromId(permissionId);
        } catch (IllegalArgumentException exception) {
            notice(sender, "message.guildengine.role.permission_invalid");
            return;
        }

        OrganizationManager.PermissionChangeStatus status =
                manager.setRolePermission(
                        sender.getUUID(),
                        roleId,
                        permission,
                        enabled
                );

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.role.permission_updated");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.role.permission_owner_only");
            case CANNOT_EDIT_OWNER -> notice(sender, "message.guildengine.role.owner_permissions_fixed");
            case INVALID_ROLE -> notice(sender, "message.guildengine.role.invalid");
            case NO_CHANGE -> notice(sender, "message.guildengine.role.permission_no_change");
        }
    }

    public static void createRole(
            ServerPlayer sender,
            OrganizationManager manager,
            String requestedName
    ) {
        OrganizationManager.CustomRoleStatus status =
                manager.createCustomRole(sender.getUUID(), requestedName);

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.role.created", requestedName.strip());
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.role.create_owner_only");
            case INVALID_NAME -> notice(sender, "message.guildengine.role.invalid_name");
            case NAME_TAKEN -> notice(sender, "message.guildengine.role.name_taken");
            case ROLE_LIMIT_REACHED -> notice(sender, "message.guildengine.role.limit_reached", singular());
            case INVALID_ROLE, NO_CHANGE -> notice(sender, "message.guildengine.role.create_failed");
        }
    }

    public static void renameRole(
            ServerPlayer sender,
            OrganizationManager manager,
            String roleId,
            String requestedName
    ) {
        OrganizationManager.CustomRoleStatus status =
                manager.renameRole(sender.getUUID(), roleId, requestedName);

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.role.renamed", requestedName.strip());
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.role.rename_owner_only");
            case INVALID_NAME -> notice(sender, "message.guildengine.role.invalid_name");
            case NAME_TAKEN -> notice(sender, "message.guildengine.role.name_taken");
            case INVALID_ROLE -> notice(sender, "message.guildengine.role.rename_invalid");
            case ROLE_LIMIT_REACHED -> notice(sender, "message.guildengine.role.operation_unavailable");
            case NO_CHANGE -> notice(sender, "message.guildengine.role.no_change");
        }
    }

    public static void deleteRole(
            ServerPlayer sender,
            OrganizationManager manager,
            String roleId
    ) {
        OrganizationManager.CustomRoleStatus status =
                manager.deleteCustomRole(sender.getUUID(), roleId);

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.role.deleted");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.role.delete_owner_only");
            case INVALID_ROLE -> notice(sender, "message.guildengine.role.delete_custom_only");
            case INVALID_NAME, NAME_TAKEN, ROLE_LIMIT_REACHED, NO_CHANGE -> notice(sender, "message.guildengine.role.delete_failed");
        }
    }

    public static void setFriendlyFire(
            ServerPlayer sender,
            OrganizationManager manager,
            boolean enabled
    ) {
        OrganizationManager.SettingsChangeStatus status =
                manager.setFriendlyFire(sender.getUUID(), enabled);

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.settings.friendly_fire_updated");
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.settings.no_permission");
            case INVALID_VALUE -> notice(sender, "message.guildengine.settings.invalid_value");
            case NO_CHANGE -> notice(sender, "message.guildengine.settings.friendly_fire_no_change");
        }
    }

    public static void setRecruitmentMode(
            ServerPlayer sender,
            OrganizationManager manager,
            String modeId
    ) {
        RecruitmentMode mode;

        try {
            mode = RecruitmentMode.fromId(modeId);
        } catch (IllegalArgumentException exception) {
            notice(sender, "message.guildengine.settings.recruitment_invalid");
            return;
        }

        OrganizationManager.SettingsChangeStatus status =
                manager.setRecruitmentMode(sender.getUUID(), mode);

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.settings.recruitment_updated", Component.translatable(mode.translationKey()));
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.settings.no_permission");
            case INVALID_VALUE -> notice(sender, "message.guildengine.settings.recruitment_invalid");
            case NO_CHANGE -> notice(sender, "message.guildengine.settings.recruitment_no_change");
        }
    }

    public static void setMemberLimit(
            ServerPlayer sender,
            OrganizationManager manager,
            String requestedLimit
    ) {
        final int limit;

        try {
            limit = Integer.parseInt(requestedLimit);
        } catch (NumberFormatException exception) {
            notice(sender, "message.guildengine.settings.member_limit_invalid");
            return;
        }

        OrganizationManager.SettingsChangeStatus status =
                manager.setMemberLimit(sender.getUUID(), limit);

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.settings.member_limit_updated", limit);
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.settings.no_permission");
            case INVALID_VALUE -> notice(sender, "message.guildengine.settings.member_limit_out_of_range");
            case NO_CHANGE -> notice(sender, "message.guildengine.settings.member_limit_no_change", limit);
        }
    }

    public static void leaveOrganization(
            ServerPlayer sender,
            OrganizationManager manager
    ) {
        OrganizationManager.LeaveStatus status =
                manager.leaveOrganization(sender.getUUID());

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.organization.left", singular());
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case OWNER_MUST_DISBAND -> notice(sender, "message.guildengine.organization.owner_must_disband", singular());
        }
    }

    public static void disbandOrganization(
            ServerPlayer sender,
            OrganizationManager manager
    ) {
        Optional<Organization> existingOrganization =
                manager.findOrganizationForPlayer(sender.getUUID());

        OrganizationManager.DisbandStatus status =
                manager.disbandOrganization(sender.getUUID());

        switch (status) {
            case SUCCESS -> {
                existingOrganization.ifPresent(organization ->
                        OrganizationChatService.get(sender.level().getServer())
                                .removeHistory(organization.id())
                );
                notice(sender, "message.guildengine.organization.disbanded", singular());
            }
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.organization.disband_owner_only", singular());
        }
    }

    public static void createOrganization(
            ServerPlayer sender,
            OrganizationManager manager,
            String requestedName,
            String requestedMotto,
            String requestedPresetId
    ) {
        String presetId = requestedPresetId == null ? "" : requestedPresetId;
        String emblemWire = "";
        int separator = presetId.indexOf('\n');
        if (separator >= 0) {
            emblemWire = presetId.substring(separator + 1);
            presetId = presetId.substring(0, separator);
        }

        OrganizationEmblem emblem = OrganizationEmblem.defaultEmblem();
        if (!emblemWire.isBlank()) {
            Optional<OrganizationEmblem> parsed = OrganizationEmblem.fromWire(emblemWire);
            if (parsed.isEmpty()) {
                notice(sender, "message.guildengine.emblem.invalid");
                return;
            }
            emblem = parsed.get();
        }

        OrganizationManager.CreationStatus status = manager.createOrganization(
                sender.getUUID(),
                sender.getName().getString(),
                requestedName,
                requestedMotto,
                presetId,
                emblem
        );

        switch (status) {
            case SUCCESS -> notice(sender, Component.translatable(
                    "message.guildengine.organization.created", singular(), requestedName.strip()
            ));
            case INVALID_NAME -> notice(sender, Component.translatable(
                    "message.guildengine.organization.invalid_name", singular()
            ));
            case INVALID_MOTTO -> notice(sender, Component.translatable(
                    "message.guildengine.motto.invalid"
            ));
            case PRESET_ROLE_LIMIT -> notice(sender, Component.translatable(
                    "message.guildengine.organization.preset_role_limit"
            ));
            case ORGANIZATION_LIMIT_REACHED -> notice(sender, Component.translatable(
                    "message.guildengine.organization.limit_reached", singular()
            ));
            case NAME_TAKEN -> notice(sender, Component.translatable(
                    "message.guildengine.organization.name_taken", singular()
            ));
            case ALREADY_IN_ORGANIZATION -> notice(sender, Component.translatable(
                    "message.guildengine.organization.already_member", singular()
            ));
        }
    }

    public static void renameOrganization(
            ServerPlayer sender,
            OrganizationManager manager,
            String requestedName
    ) {
        OrganizationManager.RenameStatus status = manager.renameOrganization(
                sender.getUUID(),
                requestedName
        );

        switch (status) {
            case SUCCESS -> notice(sender, "message.guildengine.organization.renamed", singular(), requestedName.strip());
            case NOT_IN_ORGANIZATION -> notice(sender, "message.guildengine.not_in_organization", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.organization.rename_no_permission", singular());
            case INVALID_NAME -> notice(sender, "message.guildengine.organization.invalid_name", singular());
            case NAME_TAKEN -> notice(sender, "message.guildengine.organization.name_taken", singular());
            case NO_CHANGE -> notice(sender, "message.guildengine.organization.rename_no_change", singular());
        }
    }

    public static void setLeaderTitle(
            ServerPlayer sender,
            OrganizationManager manager,
            String requestedTitle
    ) {
        OrganizationManager.LeaderTitleStatus status = manager.setLeaderTitle(
                sender.getUUID(),
                requestedTitle
        );

        switch (status) {
            case SUCCESS -> notice(sender, Component.translatable(
                    "message.guildengine.leader_title.updated",
                    requestedTitle.strip()
            ));
            case NOT_IN_ORGANIZATION -> notice(sender, Component.translatable(
                    "message.guildengine.not_in_organization",
                    singular()
            ));
            case NO_PERMISSION -> notice(sender, Component.translatable(
                    "message.guildengine.leader_title.owner_only"
            ));
            case INVALID_TITLE -> notice(sender, Component.translatable(
                    "message.guildengine.leader_title.invalid"
            ));
            case NO_CHANGE -> notice(sender, Component.translatable(
                    "message.guildengine.leader_title.no_change"
            ));
        }
    }

    public static void setMotto(
            ServerPlayer sender,
            OrganizationManager manager,
            String requestedMotto
    ) {
        OrganizationManager.MottoStatus status = manager.setMotto(
                sender.getUUID(),
                requestedMotto
        );

        switch (status) {
            case SUCCESS -> notice(sender, Component.translatable("message.guildengine.motto.updated"));
            case NOT_IN_ORGANIZATION -> notice(sender, Component.translatable(
                    "message.guildengine.not_in_organization", singular()
            ));
            case NO_PERMISSION -> notice(sender, Component.translatable("message.guildengine.motto.no_permission"));
            case INVALID_MOTTO -> notice(sender, Component.translatable("message.guildengine.motto.invalid"));
            case NO_CHANGE -> notice(sender, Component.translatable("message.guildengine.motto.no_change"));
        }
    }


    public static void setChatMessagePinned(
            ServerPlayer sender,
            OrganizationManager manager,
            String messageIdValue,
            boolean pinned
    ) {
        if (!Config.ENABLE_CHAT.get()) {
            notice(sender, "message.guildengine.chat.disabled");
            return;
        }

        UUID messageId = parseUuid(sender, messageIdValue);

        if (messageId == null) {
            return;
        }

        Optional<Organization> result =
                manager.findOrganizationForPlayer(sender.getUUID());

        if (result.isEmpty()) {
            notice(sender, "message.guildengine.chat.members_only", singular());
            return;
        }

        OrganizationChatService.PinStatus status =
                OrganizationChatService.get(sender.level().getServer()).setPinned(
                        result.get(),
                        sender.getUUID(),
                        messageId,
                        pinned
                );

        switch (status) {
            case SUCCESS -> notice(sender, pinned
                    ? "message.guildengine.chat.pinned"
                    : "message.guildengine.chat.unpinned");
            case NOT_A_MEMBER -> notice(sender, "message.guildengine.chat.not_member", singular());
            case NO_PERMISSION -> notice(sender, "message.guildengine.chat.pin_no_permission");
            case MESSAGE_NOT_FOUND -> notice(sender, "message.guildengine.chat.pin_missing");
            case PIN_LIMIT_REACHED -> notice(sender, "message.guildengine.chat.pin_limit", OrganizationChatService.MAX_PINNED_MESSAGES);
        }
    }

    public static void sendChatMessage(
            ServerPlayer sender,
            OrganizationManager manager,
            String requestedMessage
    ) {
        if (!Config.ENABLE_CHAT.get()) {
            notice(sender, "message.guildengine.chat.disabled");
            return;
        }

        Optional<Organization> result =
                manager.findOrganizationForPlayer(sender.getUUID());

        if (result.isEmpty()) {
            notice(sender, "message.guildengine.chat.members_only", singular());
            return;
        }

        Organization organization = result.get();

        OrganizationChatService.SendStatus status =
                OrganizationChatService.get(sender.level().getServer()).sendMessage(
                        organization,
                        organization.getMember(sender.getUUID()),
                        sender.getName().getString(),
                        requestedMessage
                );

        switch (status) {
            case SUCCESS -> {
            }
            case NOT_A_MEMBER -> notice(sender, "message.guildengine.chat.not_member", singular());
            case EMPTY_MESSAGE -> notice(sender, "message.guildengine.chat.empty");
            case MESSAGE_TOO_LONG -> notice(sender, "message.guildengine.chat.too_long",
                    OrganizationChatService.MAX_MESSAGE_LENGTH);
            case INVALID_CHARACTERS -> notice(sender, "message.guildengine.chat.invalid_characters");
        }
    }
}
