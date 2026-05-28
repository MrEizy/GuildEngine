package net.zic.guildengine.organization;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public final class OrganizationSettings {

    public static final Codec<OrganizationSettings> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Codec.BOOL.optionalFieldOf("friendly_fire", false)
                            .forGetter(OrganizationSettings::friendlyFire),
                    RecruitmentMode.CODEC.optionalFieldOf(
                                    "recruitment_mode",
                                    RecruitmentMode.INVITE_ONLY
                            )
                            .forGetter(OrganizationSettings::recruitmentMode),
                    Codec.INT.optionalFieldOf("member_limit", 20)
                            .forGetter(OrganizationSettings::memberLimit),
                    Codec.STRING.optionalFieldOf("leader_title", "")
                            .forGetter(OrganizationSettings::leaderTitle),
                    Codec.STRING.optionalFieldOf("motto", "")
                            .forGetter(OrganizationSettings::motto)
            ).apply(instance, OrganizationSettings::new));

    private boolean friendlyFire;
    private RecruitmentMode recruitmentMode;
    private int memberLimit;
    private String leaderTitle;
    private String motto;

    private OrganizationSettings(
            boolean friendlyFire,
            RecruitmentMode recruitmentMode,
            int memberLimit,
            String leaderTitle,
            String motto
    ) {
        this.friendlyFire = friendlyFire;
        this.recruitmentMode = recruitmentMode;
        this.memberLimit = memberLimit;
        this.leaderTitle = leaderTitle;
        this.motto = motto;
    }

    public static OrganizationSettings create(
            boolean friendlyFire,
            int memberLimit,
            String leaderTitle,
            String motto
    ) {
        return new OrganizationSettings(
                friendlyFire,
                RecruitmentMode.INVITE_ONLY,
                memberLimit,
                leaderTitle,
                motto
        );
    }

    public static OrganizationSettings defaultsForLoad() {

        return create(false, 20, "", "");
    }

    public OrganizationSettings copy() {
        return new OrganizationSettings(
                friendlyFire,
                recruitmentMode,
                memberLimit,
                leaderTitle,
                motto
        );
    }

    public boolean friendlyFire() {
        return friendlyFire;
    }

    public RecruitmentMode recruitmentMode() {
        return recruitmentMode;
    }

    public int memberLimit() {
        return memberLimit;
    }

    public String leaderTitle() {
        return leaderTitle;
    }

    public String motto() {
        return motto;
    }

    public String leaderTitleOrDefault(String fallback) {
        return leaderTitle == null || leaderTitle.isBlank() ? fallback : leaderTitle;
    }

    public boolean setFriendlyFire(boolean enabled) {
        if (friendlyFire == enabled) {
            return false;
        }

        friendlyFire = enabled;
        return true;
    }

    public boolean setRecruitmentMode(RecruitmentMode mode) {
        if (recruitmentMode == mode) {
            return false;
        }

        recruitmentMode = mode;
        return true;
    }

    public boolean setMemberLimit(int limit) {
        if (memberLimit == limit) {
            return false;
        }

        memberLimit = limit;
        return true;
    }

    public boolean setLeaderTitle(String title) {
        if (leaderTitle.equals(title)) {
            return false;
        }

        leaderTitle = title;
        return true;
    }

    public boolean setMotto(String value) {
        if (motto.equals(value)) {
            return false;
        }

        motto = value;
        return true;
    }
}
