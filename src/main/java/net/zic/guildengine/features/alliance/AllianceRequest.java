package net.zic.guildengine.features.alliance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.UUID;


public record AllianceRequest(
        UUID id,
        UUID senderOrganizationId,
        UUID targetOrganizationId,
        long createdAt
) {

    private static final Codec<UUID> UUID_CODEC =
            Codec.STRING.xmap(UUID::fromString, UUID::toString);

    public static final Codec<AllianceRequest> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    UUID_CODEC.fieldOf("id").forGetter(AllianceRequest::id),
                    UUID_CODEC.fieldOf("sender_organization_id").forGetter(AllianceRequest::senderOrganizationId),
                    UUID_CODEC.fieldOf("target_organization_id").forGetter(AllianceRequest::targetOrganizationId),
                    Codec.LONG.optionalFieldOf("created_at", 0L).forGetter(AllianceRequest::createdAt)
            ).apply(instance, AllianceRequest::new));

    public static AllianceRequest create(
            UUID senderOrganizationId,
            UUID targetOrganizationId
    ) {
        return new AllianceRequest(
                UUID.randomUUID(),
                senderOrganizationId,
                targetOrganizationId,
                System.currentTimeMillis()
        );
    }

    public boolean involves(UUID organizationId) {
        return senderOrganizationId.equals(organizationId)
                || targetOrganizationId.equals(organizationId);
    }

    public UUID otherOrganizationId(UUID organizationId) {
        if (senderOrganizationId.equals(organizationId)) {
            return targetOrganizationId;
        }

        if (targetOrganizationId.equals(organizationId)) {
            return senderOrganizationId;
        }

        return null;
    }
}
