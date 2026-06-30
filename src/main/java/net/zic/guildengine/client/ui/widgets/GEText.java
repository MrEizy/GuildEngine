package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.elements.built_in.EasyLabel;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.config.ClientConfig;

public final class GEText extends EasyLabel {

    public GEText(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            String text,
            int color,
            float scale
    ) {
        this(frame, x, y, width, height, Component.literal(text), color, scale);
    }

    public GEText(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            Component text,
            int color,
            float scale
    ) {
        super(frame);

        getPositioning().setX(x);
        getPositioning().setY(y);

        setWidth(width);
        setHeight(height);

        setText(text);
        setTextColor(color);
        setTextScale(scale * ClientConfig.textScaleMultiplier());
    }

    public GEText centered() {
        setTextPositioningX(TextPositionRule.CENTER);
        return this;
    }

    public GEText rightAligned() {
        setTextPositioningX(TextPositionRule.END);
        return this;
    }
}
