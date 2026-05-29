package net.zic.guildengine.organization;

import net.minecraft.network.chat.Component;

public final class OrganizationRoleText {

    private static final String TRANSLATION_PREFIX = "\u0001guildengine.translation:";

    private OrganizationRoleText() {
    }

    public static String translated(String translationKey) {
        return TRANSLATION_PREFIX + translationKey;
    }

    public static Component component(String value, String fallbackTranslationKey) {
        if (isTranslated(value)) {
            return Component.translatable(value.substring(TRANSLATION_PREFIX.length()));
        }

        if (value == null || value.isBlank()) {
            return Component.translatable(fallbackTranslationKey);
        }

        return Component.literal(value);
    }

    public static String editableValue(String value) {
        return isTranslated(value)
                ? Component.translatable(value.substring(TRANSLATION_PREFIX.length())).getString()
                : value;
    }

    private static boolean isTranslated(String value) {
        return value != null && value.startsWith(TRANSLATION_PREFIX);
    }
}
