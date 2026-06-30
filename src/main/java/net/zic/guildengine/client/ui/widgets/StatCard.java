package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;

public final class StatCard extends GEPanel {

    public StatCard(
            UIFrame frame,
            int x,
            int y,
            int width,
            String label,
            String value,
            int valueColor
    ) {
        this(frame, x, y, width, Component.literal(label), Component.literal(value), valueColor);
    }

    public StatCard(
            UIFrame frame,
            int x,
            int y,
            int width,
            Component label,
            Component value,
            int valueColor
    ) {
        super(
                frame,
                x,
                y,
                width,
                39,
                GuildEngineTheme.PANEL_RAISED,
                GuildEngineTheme.BORDER
        );

        addChild(new GEText(
                frame,
                7,
                6,
                width - 14,
                9,
                label,
                GuildEngineTheme.TEXT_MUTED,
                0.72f
        ));

        addChild(new GEText(
                frame,
                7,
                20,
                width - 14,
                12,
                value,
                valueColor,
                0.95f
        ));
    }
}
