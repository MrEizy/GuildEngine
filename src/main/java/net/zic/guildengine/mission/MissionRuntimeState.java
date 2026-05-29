package net.zic.guildengine.mission;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

public final class MissionRuntimeState {

    public static final MissionRuntimeState EMPTY = new MissionRuntimeState(0L, List.of());

    public static final Codec<MissionRuntimeState> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Codec.LONG.optionalFieldOf("deadline_duration_millis", 0L)
                            .forGetter(MissionRuntimeState::deadlineDurationMillis),
                    MissionParticipant.CODEC.listOf().optionalFieldOf("participants", List.of())
                            .forGetter(MissionRuntimeState::participants)
            ).apply(instance, MissionRuntimeState::new));

    private final long deadlineDurationMillis;
    private final List<MissionParticipant> participants;

    public MissionRuntimeState(long deadlineDurationMillis, List<MissionParticipant> participants) {
        this.deadlineDurationMillis = Math.max(0L, deadlineDurationMillis);
        this.participants = List.copyOf(participants);
    }

    public long deadlineDurationMillis() {
        return deadlineDurationMillis;
    }

    public List<MissionParticipant> participants() {
        return participants;
    }
}
