package net.zic.guildengine.organization;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.UUID;

public record OrganizationInvitation(UUID playerId, String lastKnownName) {

    private static final Codec<UUID> UUID_CODEC =
            Codec.STRING.xmap(UUID::fromString, UUID::toString);

    public static final Codec<OrganizationInvitation> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    UUID_CODEC.fieldOf("player_id")
                            .forGetter(OrganizationInvitation::playerId),

                    Codec.STRING.optionalFieldOf("last_known_name", "")
                            .forGetter(OrganizationInvitation::lastKnownName)
            ).apply(instance, OrganizationInvitation::new));
}