package net.zic.guildengine.organization;

import com.mojang.serialization.Codec;

import java.util.Arrays;

public enum RecruitmentMode {

    INVITE_ONLY("invite_only", "Invite Only"),
    OPEN("open", "Open"),
    CLOSED("closed", "Closed");

    public static final Codec<RecruitmentMode> CODEC = Codec.STRING.xmap(
            RecruitmentMode::fromId,
            RecruitmentMode::id
    );

    private final String id;
    private final String displayName;

    private RecruitmentMode(String id, String displayName) {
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
        return "gui.guildengine.recruitment_mode." + id;
    }

    public RecruitmentMode next() {
        return switch (this) {
            case INVITE_ONLY -> OPEN;
            case OPEN -> CLOSED;
            case CLOSED -> INVITE_ONLY;
        };
    }

    public static RecruitmentMode fromId(String id) {
        return Arrays.stream(values())
                .filter(mode -> mode.id.equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown recruitment mode: " + id
                ));
    }
}
