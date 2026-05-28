package net.zic.guildengine.organization;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.UUID;

public record OrganizationMember(UUID playerId, String lastKnownName, String roleId) {

    private static final Codec<UUID> UUID_CODEC =
            Codec.STRING.xmap(UUID::fromString, UUID::toString);

    public static final Codec<OrganizationMember> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    UUID_CODEC.fieldOf("player_id").forGetter(OrganizationMember::playerId),
                    Codec.STRING.optionalFieldOf("last_known_name", "")
                            .forGetter(OrganizationMember::lastKnownName),
                    Codec.STRING.fieldOf("role_id").forGetter(OrganizationMember::roleId)
            ).apply(instance, OrganizationMember::new));
}