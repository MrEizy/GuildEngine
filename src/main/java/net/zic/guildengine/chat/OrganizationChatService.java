package net.zic.guildengine.chat;

import net.minecraft.server.MinecraftServer;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationMember;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;


public final class OrganizationChatService {

    public static final int MAX_MESSAGE_LENGTH = 120;
    public static final int MAX_HISTORY_MESSAGES = 30;

    private static final Map<MinecraftServer, OrganizationChatService> SERVICES =
            Collections.synchronizedMap(new WeakHashMap<>());

    private final Map<UUID, Deque<OrganizationChatMessage>> histories =
            new HashMap<>();

    private OrganizationChatService() {
    }

    public static OrganizationChatService get(MinecraftServer server) {
        return SERVICES.computeIfAbsent(
                server,
                ignored -> new OrganizationChatService()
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

        Deque<OrganizationChatMessage> history =
                histories.computeIfAbsent(
                        organization.id(),
                        ignored -> new ArrayDeque<>()
                );

        history.addLast(new OrganizationChatMessage(
                sender.playerId(),
                senderName,
                sender.roleId(),
                message
        ));

        while (history.size() > MAX_HISTORY_MESSAGES) {
            history.removeFirst();
        }

        return SendStatus.SUCCESS;
    }

    public List<OrganizationChatMessage> history(UUID organizationId) {
        Deque<OrganizationChatMessage> history = histories.get(organizationId);

        if (history == null) {
            return List.of();
        }

        return List.copyOf(history);
    }

    public void removeHistory(UUID organizationId) {
        histories.remove(organizationId);
    }

    public enum SendStatus {
        SUCCESS,
        NOT_A_MEMBER,
        EMPTY_MESSAGE,
        MESSAGE_TOO_LONG,
        INVALID_CHARACTERS
    }
}
