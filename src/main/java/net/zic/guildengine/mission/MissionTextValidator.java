package net.zic.guildengine.mission;

/**
 * Validates the user-authored text portion of mission definitions.
 */
final class MissionTextValidator {

    private MissionTextValidator() {
    }

    static MissionText validate(
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText
    ) {
        String title = requestedTitle.strip();
        String description = requestedDescription.strip();
        String rewardText = requestedRewardText.strip();

        if (!isValidText(title, MissionManager.MIN_TITLE_LENGTH, MissionManager.MAX_TITLE_LENGTH)) {
            return MissionText.invalid(MissionManager.CreateStatus.INVALID_TITLE);
        }
        if (!isValidOptionalText(description, MissionManager.MAX_DESCRIPTION_LENGTH)) {
            return MissionText.invalid(MissionManager.CreateStatus.INVALID_DESCRIPTION);
        }
        if (!isValidOptionalText(rewardText, MissionManager.MAX_REWARD_LENGTH)) {
            return MissionText.invalid(MissionManager.CreateStatus.INVALID_REWARD);
        }

        return new MissionText(MissionManager.CreateStatus.SUCCESS, title, description, rewardText);
    }

    private static boolean isValidText(String value, int minimumLength, int maximumLength) {
        return value.length() >= minimumLength
                && value.length() <= maximumLength
                && value.chars().noneMatch(Character::isISOControl);
    }

    private static boolean isValidOptionalText(String value, int maximumLength) {
        return value.length() <= maximumLength
                && value.chars().noneMatch(Character::isISOControl);
    }

    record MissionText(
            MissionManager.CreateStatus status,
            String title,
            String description,
            String rewardText
    ) {
        private static MissionText invalid(MissionManager.CreateStatus status) {
            return new MissionText(status, "", "", "");
        }
    }
}
