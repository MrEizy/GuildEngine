package net.zic.guildengine.features.mission;

import com.mojang.serialization.Codec;

import java.util.Arrays;

public enum MissionAssignmentMode {

    DIRECT("direct", "Direct Assignment"),
    OPEN("open", "Open to Members"),
    COMPETITIVE("competitive", "Competitive Open Board");

    public static final Codec<MissionAssignmentMode> CODEC = Codec.STRING.xmap(
            MissionAssignmentMode::fromId,
            MissionAssignmentMode::id
    );

    private final String id;
    private final String displayName;

    private MissionAssignmentMode(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public static MissionAssignmentMode fromId(String id) {
        return Arrays.stream(values())
                .filter(mode -> mode.id.equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown mission assignment mode: " + id));
    }
}
