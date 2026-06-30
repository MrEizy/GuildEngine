package net.zic.guildengine.client.ui.core;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.layout.positioning.rules.PositioningRules;

public final class GuildLayout {

    private GuildLayout() {
    }

    public static void center(RenderableElement element, int width, int height) {
        element.getPositioning().setXPositioningRule(PositioningRules.CENTER);
        element.getPositioning().setYPositioningRule(PositioningRules.CENTER);
        element.getPositioning().setX(-width / 2);
        element.getPositioning().setY(-height / 2);
    }

    public static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    public static String shorten(String text, int maximumLength) {
        if (text == null || maximumLength <= 0) {
            return "";
        }

        return text.length() <= maximumLength
                ? text
                : text.substring(0, Math.max(0, maximumLength - 2)) + "..";
    }
}
