package net.zic.guildengine.features.alliance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.UUID;


public record OrganizationAlliance(
        UUID id,
        UUID firstOrganizationId,
        UUID secondOrganizationId,
        long establishedAt
) {

    private static final Codec<UUID> UUID_CODEC =
            Codec.STRING.xmap(UUID::fromString, UUID::toString);

    public static final Codec<OrganizationAlliance> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    UUID_CODEC.fieldOf("id").forGetter(OrganizationAlliance::id),
                    UUID_CODEC.fieldOf("first_organization_id").forGetter(OrganizationAlliance::firstOrganizationId),
                    UUID_CODEC.fieldOf("second_organization_id").forGetter(OrganizationAlliance::secondOrganizationId),
                    Codec.LONG.optionalFieldOf("established_at", 0L).forGetter(OrganizationAlliance::establishedAt)
            ).apply(instance, OrganizationAlliance::new));

    public static OrganizationAlliance create(UUID firstOrganizationId, UUID secondOrganizationId) {
        return new OrganizationAlliance(
                UUID.randomUUID(),
                firstOrganizationId,
                secondOrganizationId,
                System.currentTimeMillis()
        );
    }

    public boolean involves(UUID organizationId) {
        return firstOrganizationId.equals(organizationId)
                || secondOrganizationId.equals(organizationId);
    }

    public boolean links(UUID firstId, UUID secondId) {
        return (firstOrganizationId.equals(firstId) && secondOrganizationId.equals(secondId))
                || (firstOrganizationId.equals(secondId) && secondOrganizationId.equals(firstId));
    }

    public UUID otherOrganizationId(UUID organizationId) {
        if (firstOrganizationId.equals(organizationId)) {
            return secondOrganizationId;
        }

        if (secondOrganizationId.equals(organizationId)) {
            return firstOrganizationId;
        }

        return null;
    }
}
