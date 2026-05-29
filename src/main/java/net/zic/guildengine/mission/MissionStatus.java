package net.zic.guildengine.mission;

import com.mojang.serialization.Codec;

import java.util.Arrays;

public enum MissionStatus {

    OPEN("open", "Available", 0),
    ASSIGNED("assigned", "Assigned", 1),
    READY_FOR_REVIEW("ready_for_review", "Ready for Review", 2),
    COMPLETED("completed", "Completed", 3),
    EXPIRED("expired", "Expired", 4),
    CANCELLED("cancelled", "Cancelled", 5);

    public static final Codec<MissionStatus> CODEC = Codec.STRING.xmap(
            MissionStatus::fromId,
            MissionStatus::id
    );

    private final String id;
    private final String displayName;
    private final int sortOrder;

    private MissionStatus(String id, String displayName, int sortOrder) {
        this.id = id;
        this.displayName = displayName;
        this.sortOrder = sortOrder;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public String translationKey() {
        return "gui.guildengine.mission.status." + id;
    }

    public int sortOrder() {
        return sortOrder;
    }

    public boolean isTerminal() {
        return this == COMPLETED || this == EXPIRED || this == CANCELLED;
    }

    public static MissionStatus fromId(String id) {
        return Arrays.stream(values())
                .filter(status -> status.id.equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown mission status: " + id));
    }
}
