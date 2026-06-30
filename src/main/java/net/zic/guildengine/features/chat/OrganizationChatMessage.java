package net.zic.guildengine.features.chat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.UUID;

public record OrganizationChatMessage(
        UUID id,
        UUID senderId,
        String senderName,
        String senderRoleId,
        String message,
        long sentAtMillis,
        boolean pinned
) {
    private static final Codec<UUID> UUID_CODEC =
            Codec.STRING.xmap(UUID::fromString, UUID::toString);

    public static final Codec<OrganizationChatMessage> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    UUID_CODEC.fieldOf("id")
                            .forGetter(OrganizationChatMessage::id),

                    UUID_CODEC.fieldOf("sender_id")
                            .forGetter(OrganizationChatMessage::senderId),

                    Codec.STRING.fieldOf("sender_name")
                            .forGetter(OrganizationChatMessage::senderName),

                    Codec.STRING.fieldOf("sender_role_id")
                            .forGetter(OrganizationChatMessage::senderRoleId),

                    Codec.STRING.fieldOf("message")
                            .forGetter(OrganizationChatMessage::message),

                    Codec.LONG.fieldOf("sent_at_millis")
                            .forGetter(OrganizationChatMessage::sentAtMillis),

                    Codec.BOOL.optionalFieldOf("pinned", false)
                            .forGetter(OrganizationChatMessage::pinned)
            ).apply(instance, OrganizationChatMessage::new));

    public OrganizationChatMessage withPinned(boolean pinned) {
        return new OrganizationChatMessage(
                id,
                senderId,
                senderName,
                senderRoleId,
                message,
                sentAtMillis,
                pinned
        );
    }
}
