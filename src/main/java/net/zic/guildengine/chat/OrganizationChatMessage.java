package net.zic.guildengine.chat;

import java.util.UUID;


public record OrganizationChatMessage(
        UUID senderId,
        String senderName,
        String senderRoleId,
        String message
) {
}
