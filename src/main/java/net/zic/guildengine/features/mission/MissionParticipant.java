package net.zic.guildengine.features.mission;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.UUID;

public final class MissionParticipant {

    private static final Codec<UUID> UUID_CODEC = Codec.STRING.xmap(UUID::fromString, UUID::toString);

    public static final Codec<MissionParticipant> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    UUID_CODEC.fieldOf("member_id").forGetter(MissionParticipant::memberId),
                    MissionObjective.CODEC.fieldOf("objective").forGetter(MissionParticipant::objective)
            ).apply(instance, MissionParticipant::new));

    private final UUID memberId;
    private final MissionObjective objective;

    public MissionParticipant(UUID memberId, MissionObjective objective) {
        this.memberId = memberId;
        this.objective = objective;
    }

    public static MissionParticipant create(UUID memberId, MissionObjective objectiveTemplate) {
        return new MissionParticipant(memberId, objectiveTemplate.freshCopy());
    }

    public UUID memberId() {
        return memberId;
    }

    public MissionObjective objective() {
        return objective;
    }
}
