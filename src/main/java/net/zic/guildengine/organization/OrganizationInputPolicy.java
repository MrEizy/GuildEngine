package net.zic.guildengine.organization;

/**
 * Central validation rules for user-authored organisation text.
 */
final class OrganizationInputPolicy {

    private static final int MIN_NAME_LENGTH = 3;
    private static final int MAX_NAME_LENGTH = 32;
    private static final int MIN_ROLE_NAME_LENGTH = 2;
    private static final int MAX_ROLE_NAME_LENGTH = 20;
    private static final int MIN_LEADER_TITLE_LENGTH = 2;
    private static final int MAX_LEADER_TITLE_LENGTH = 32;
    private static final int MAX_MOTTO_LENGTH = 64;

    private OrganizationInputPolicy() {
    }

    static boolean isValidName(String name) {
        return hasSafeLength(name, MIN_NAME_LENGTH, MAX_NAME_LENGTH);
    }

    static boolean isValidRoleName(String name) {
        return hasSafeLength(name, MIN_ROLE_NAME_LENGTH, MAX_ROLE_NAME_LENGTH);
    }

    static boolean isValidLeaderTitle(String title) {
        return hasSafeLength(title, MIN_LEADER_TITLE_LENGTH, MAX_LEADER_TITLE_LENGTH);
    }

    static boolean isValidMotto(String motto) {
        return motto.length() <= MAX_MOTTO_LENGTH
                && hasNoControlCharacters(motto);
    }

    private static boolean hasSafeLength(String value, int minimumLength, int maximumLength) {
        return value.length() >= minimumLength
                && value.length() <= maximumLength
                && hasNoControlCharacters(value);
    }

    private static boolean hasNoControlCharacters(String value) {
        return value.chars().noneMatch(Character::isISOControl);
    }
}
