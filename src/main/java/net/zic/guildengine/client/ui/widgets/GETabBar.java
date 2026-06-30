package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

public final class GETabBar<T> extends GEPanel {

    private final UIFrame frame;
    private final List<T> tabs;
    private final Function<T, Component> labelProvider;
    private final Consumer<T> selectionChanged;
    private final RenderableElement buttonHost;
    private final int buttonWidth;
    private final int buttonHeight;
    private final int gap;

    private T selected;

    public GETabBar(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            List<T> tabs,
            T selected,
            Function<T, Component> labelProvider,
            Consumer<T> selectionChanged
    ) {
        super(frame, x, y, width, height, GuildEngineTheme.NAVIGATION, GuildEngineTheme.BORDER);
        this.frame = frame;
        this.tabs = List.copyOf(tabs);
        this.selected = selected;
        this.labelProvider = labelProvider;
        this.selectionChanged = selectionChanged;
        this.buttonHost = new RenderableElement(frame, 0, 0);
        this.gap = 4;
        this.buttonHeight = Math.max(16, height - 8);
        this.buttonWidth = this.tabs.isEmpty()
                ? width - 8
                : Math.max(24, (width - 8 - ((this.tabs.size() - 1) * gap)) / this.tabs.size());

        addChild(buttonHost);
        rebuildButtons();
    }

    public void select(T selected) {
        if (Objects.equals(this.selected, selected)) {
            return;
        }

        this.selected = selected;
        rebuildButtons();
    }

    private void rebuildButtons() {
        buttonHost.removeChildren();
        int x = 4;

        for (T tab : tabs) {
            GEButton button = new GEButton(
                    frame,
                    x,
                    4,
                    buttonWidth,
                    buttonHeight,
                    labelProvider.apply(tab),
                    () -> selectionChanged.accept(tab)
            );
            button.setSelected(Objects.equals(tab, selected));
            buttonHost.addChild(button);
            x += buttonWidth + gap;
        }
    }
}
