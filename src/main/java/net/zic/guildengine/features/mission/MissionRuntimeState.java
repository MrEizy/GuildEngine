package net.zic.guildengine.features.mission;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

public final class MissionRuntimeState {

    public static final MissionRuntimeState EMPTY = new MissionRuntimeState(0L, List.of(), "");

    public static final Codec<MissionRuntimeState> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Codec.LONG.optionalFieldOf("deadline_duration_millis", 0L)
                            .forGetter(MissionRuntimeState::deadlineDurationMillis),
                    MissionParticipant.CODEC.listOf().optionalFieldOf("participants", List.of())
                            .forGetter(MissionRuntimeState::participants),
                    Codec.STRING.optionalFieldOf("target_role_id", "")
                            .forGetter(MissionRuntimeState::targetRoleId)
            ).apply(instance, MissionRuntimeState::new));

    private final long deadlineDurationMillis;
    private final List<MissionParticipant> participants;
    private final String targetRoleId;

    public MissionRuntimeState(long deadlineDurationMillis, List<MissionParticipant> participants) {
        this(deadlineDurationMillis, participants, "");
    }

    public MissionRuntimeState(long deadlineDurationMillis, List<MissionParticipant> participants, String targetRoleId) {
        this.deadlineDurationMillis = Math.max(0L, deadlineDurationMillis);
        this.participants = List.copyOf(participants);
        this.targetRoleId = targetRoleId == null ? "" : targetRoleId.strip();
    }

    public long deadlineDurationMillis() {
        return deadlineDurationMillis;
    }

    public List<MissionParticipant> participants() {
        return participants;
    }

    public String targetRoleId() {
        return targetRoleId;
    }
}
