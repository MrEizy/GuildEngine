package net.zic.guildengine.features.activity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.UUID;

public record OrganizationActivityLogEntry(
        UUID id,
        String categoryId,
        String actionId,
        UUID actorId,
        String actorName,
        String subject,
        String detail,
        long createdAtMillis
) {

    private static final Codec<UUID> UUID_CODEC =
            Codec.STRING.xmap(UUID::fromString, UUID::toString);

    public static final Codec<OrganizationActivityLogEntry> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    UUID_CODEC.fieldOf("id").forGetter(OrganizationActivityLogEntry::id),
                    Codec.STRING.fieldOf("category").forGetter(OrganizationActivityLogEntry::categoryId),
                    Codec.STRING.fieldOf("action").forGetter(OrganizationActivityLogEntry::actionId),
                    UUID_CODEC.fieldOf("actor_id").forGetter(OrganizationActivityLogEntry::actorId),
                    Codec.STRING.optionalFieldOf("actor_name", "").forGetter(OrganizationActivityLogEntry::actorName),
                    Codec.STRING.optionalFieldOf("subject", "").forGetter(OrganizationActivityLogEntry::subject),
                    Codec.STRING.optionalFieldOf("detail", "").forGetter(OrganizationActivityLogEntry::detail),
                    Codec.LONG.fieldOf("created_at").forGetter(OrganizationActivityLogEntry::createdAtMillis)
            ).apply(instance, OrganizationActivityLogEntry::new));

    public static OrganizationActivityLogEntry create(
            OrganizationActivityCategory category,
            String actionId,
            UUID actorId,
            String actorName,
            String subject,
            String detail
    ) {
        UUID safeActorId = actorId == null ? new UUID(0L, 0L) : actorId;
        return new OrganizationActivityLogEntry(
                UUID.randomUUID(),
                category.id(),
                actionId == null ? "unknown" : actionId,
                safeActorId,
                actorName == null ? "" : actorName,
                subject == null ? "" : subject,
                detail == null ? "" : detail,
                System.currentTimeMillis()
        );
    }
}
