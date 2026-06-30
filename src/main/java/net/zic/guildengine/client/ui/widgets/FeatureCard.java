package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;

public final class FeatureCard extends HoverAwareButton {

    private final Component title;
    private final Component subtitle;
    private final boolean implemented;
    private final boolean featureEnabled;
    private final Runnable action;

    public FeatureCard(
            UIFrame frame,
            int x,
            int y,
            int width,
            String title,
            String subtitle,
            boolean implemented,
            boolean featureEnabled,
            Runnable action
    ) {
        this(frame, x, y, width, Component.literal(title), Component.literal(subtitle),
                implemented, featureEnabled, action);
    }

    public FeatureCard(
            UIFrame frame,
            int x,
            int y,
            int width,
            Component title,
            Component subtitle,
            boolean implemented,
            boolean featureEnabled,
            Runnable action
    ) {
        super(frame, x, y);

        this.title = title;
        this.subtitle = subtitle;
        this.implemented = implemented;
        this.featureEnabled = featureEnabled;
        this.action = action;

        setWidth(width);
        setHeight(52);
    }

    @Override
    public void onClick() {
        if (implemented && featureEnabled && action != null) {
            action.run();
        }
    }

    @Override
    public void render(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        boolean usable = implemented && featureEnabled;

        int background = usable && isHovered()
                ? GuildEngineTheme.PANEL_HOVERED
                : GuildEngineTheme.PANEL_RAISED;

        int border = usable && isHovered()
                ? GuildEngineTheme.GOLD_DARK
                : GuildEngineTheme.BORDER;

        graphics.fill(0, 0, getWidth(), getHeight(), background);
        graphics.fill(0, 0, getWidth(), 1, border);
        graphics.fill(0, getHeight() - 1, getWidth(), getHeight(), border);
        graphics.fill(0, 0, 1, getHeight(), border);
        graphics.fill(getWidth() - 1, 0, getWidth(), getHeight(), border);

        int titleColor = usable
                ? GuildEngineTheme.TEXT_PRIMARY
                : GuildEngineTheme.TEXT_MUTED;

        int stateColor = !featureEnabled
                ? GuildEngineTheme.TEXT_DARK
                : implemented
                ? GuildEngineTheme.JADE
                : GuildEngineTheme.GOLD_MUTED;

        Component state = !featureEnabled
                ? Component.translatable("gui.guildengine.state.off")
                : implemented
                ? Component.translatable("gui.guildengine.state.open")
                : Component.translatable("gui.guildengine.state.soon");

        graphics.text(
                Minecraft.getInstance().font,
                title.getVisualOrderText(),
                10,
                10,
                titleColor,
                true
        );

        graphics.text(
                Minecraft.getInstance().font,
                subtitle.getVisualOrderText(),
                10,
                29,
                GuildEngineTheme.TEXT_MUTED,
                true
        );

        int stateWidth = Minecraft.getInstance().font.width(state);

        graphics.text(
                Minecraft.getInstance().font,
                state.getVisualOrderText(),
                getWidth() - stateWidth - 9,
                10,
                stateColor,
                true
        );
    }
}
