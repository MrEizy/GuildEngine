package net.zic.guildengine.features.mission;

import com.mojang.serialization.Codec;

import java.util.Arrays;

public enum MissionStatus {

    OPEN("open", "Available", 0),
    PENDING_ACCEPTANCE("pending_acceptance", "Awaiting Acceptance", 1),
    ASSIGNED("assigned", "Active", 2),
    READY_FOR_REVIEW("ready_for_review", "Ready for Review", 3),
    COMPLETED("completed", "Completed", 4),
    EXPIRED("expired", "Expired", 5),
    CANCELLED("cancelled", "Cancelled", 6);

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
