package net.zic.guildengine.features.chat;

import net.minecraft.server.MinecraftServer;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.features.activity.OrganizationActivityCategory;
import net.zic.guildengine.features.activity.OrganizationActivityLogger;
import net.zic.guildengine.data.GuildEngineSavedData;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationMember;
import net.zic.guildengine.organization.OrganizationPermission;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Map;

public final class OrganizationChatService {

    public static final int MAX_MESSAGE_LENGTH = 120;
    public static final int DEFAULT_HISTORY_MESSAGES = 30;
    public static final int MAX_PINNED_MESSAGES = 16;

    private static final Map<MinecraftServer, OrganizationChatService> SERVICES =
            Collections.synchronizedMap(new WeakHashMap<>());

    private final GuildEngineSavedData data;

    private OrganizationChatService(MinecraftServer server) {
        this.data = GuildEngineSavedData.get(server);
    }

    public static OrganizationChatService get(MinecraftServer server) {
        return SERVICES.computeIfAbsent(
                server,
                OrganizationChatService::new
        );
    }

    public SendStatus sendMessage(
            Organization organization,
            OrganizationMember sender,
            String senderName,
            String requestedMessage
    ) {
        if (sender == null || !organization.containsMember(sender.playerId())) {
            return SendStatus.NOT_A_MEMBER;
        }

        String message = requestedMessage == null
                ? ""
                : requestedMessage.strip();

        if (message.isBlank()) {
            return SendStatus.EMPTY_MESSAGE;
        }

        if (message.length() > MAX_MESSAGE_LENGTH) {
            return SendStatus.MESSAGE_TOO_LONG;
        }

        if (message.codePoints().anyMatch(Character::isISOControl)) {
            return SendStatus.INVALID_CHARACTERS;
        }

        organization.addChatMessage(new OrganizationChatMessage(
                UUID.randomUUID(),
                sender.playerId(),
                senderName,
                sender.roleId(),
                message,
                System.currentTimeMillis(),
                false
        ), historyLimit());
        data.markChanged();

        return SendStatus.SUCCESS;
    }

    public PinStatus setPinned(
            Organization organization,
            UUID senderId,
            UUID messageId,
            boolean pinned
    ) {
        if (!organization.containsMember(senderId)) {
            return PinStatus.NOT_A_MEMBER;
        }

        if (!organization.hasPermission(senderId, OrganizationPermission.MANAGE_CHAT)) {
            return PinStatus.NO_PERMISSION;
        }

        if (pinned && organization.pinnedChatMessages().size() >= MAX_PINNED_MESSAGES) {
            OrganizationChatMessage existing = organization.chatMessage(messageId);
            if (existing == null || !existing.pinned()) {
                return PinStatus.PIN_LIMIT_REACHED;
            }
        }

        OrganizationChatMessage message = organization.chatMessage(messageId);
        if (!organization.setChatMessagePinned(messageId, pinned)) {
            return PinStatus.MESSAGE_NOT_FOUND;
        }

        OrganizationActivityLogger.record(
                organization,
                OrganizationActivityCategory.CHAT,
                pinned ? "chat_message_pinned" : "chat_message_unpinned",
                senderId,
                "",
                message == null ? "" : message.senderName(),
                message == null ? "" : message.message()
        );
        data.markChanged();
        return PinStatus.SUCCESS;
    }

    public List<OrganizationChatMessage> history(Organization organization) {
        return organization.chatMessages();
    }

    public List<OrganizationChatMessage> history(UUID organizationId) {
        return data.findById(organizationId)
                .map(Organization::chatMessages)
                .orElse(List.of());
    }

    public void removeHistory(UUID organizationId) {
        data.findById(organizationId).ifPresent(organization -> {
            organization.clearChatMessages();
            data.markChanged();
        });
    }

    private static int historyLimit() {
        return Config.CHAT_HISTORY_LIMIT == null
                ? DEFAULT_HISTORY_MESSAGES
                : Config.CHAT_HISTORY_LIMIT.get();
    }

    public enum SendStatus {
        SUCCESS,
        NOT_A_MEMBER,
        EMPTY_MESSAGE,
        MESSAGE_TOO_LONG,
        INVALID_CHARACTERS
    }

    public enum PinStatus {
        SUCCESS,
        NOT_A_MEMBER,
        NO_PERMISSION,
        MESSAGE_NOT_FOUND,
        PIN_LIMIT_REACHED
    }
}
