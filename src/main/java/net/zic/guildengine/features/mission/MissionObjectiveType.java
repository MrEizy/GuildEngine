package net.zic.guildengine.features.mission;

import com.mojang.serialization.Codec;

import java.util.Arrays;

public enum MissionObjectiveType {

    FREEFORM("freeform", "Freeform"),
    KILL_ENTITY("kill_entity", "Kill Entity"),
    GATHER_ITEM("gather_item", "Gather Item"),
    DELIVER_ITEM("deliver_item", "Deliver Item"),
    VISIT_LOCATION("visit_location", "Visit Location");

    public static final Codec<MissionObjectiveType> CODEC = Codec.STRING.xmap(
            MissionObjectiveType::fromId,
            MissionObjectiveType::id
    );

    private final String id;
    private final String displayName;

    private MissionObjectiveType(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public String translationKey() {
        return "gui.guildengine.mission.objective." + id;
    }

    public boolean tracksProgress() {
        return this != FREEFORM;
    }

    public boolean requiresRegistryTarget() {
        return this == KILL_ENTITY || this == GATHER_ITEM || this == DELIVER_ITEM;
    }

    public boolean usesItemTarget() {
        return this == GATHER_ITEM || this == DELIVER_ITEM;
    }

    public boolean supportsAutomaticCompletion() {
        return this != FREEFORM;
    }

    public static MissionObjectiveType fromId(String id) {
        return Arrays.stream(values())
                .filter(type -> type.id.equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown mission objective type: " + id));
    }
}
