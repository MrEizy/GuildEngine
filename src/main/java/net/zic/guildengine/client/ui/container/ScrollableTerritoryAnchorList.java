package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.function.Consumer;

public final class ScrollableTerritoryAnchorList extends UiSurface {

    private static final int VISIBLE_ROWS = 1;

    private final UIFrame frame;
    private final OrganizationDashboardPayload payload;
    private final Consumer<String> selectedAnchorChanged;
    private final RenderableElement rowsHost;
    private final UiText rangeText;

    private String selectedAnchorId;
    private int scrollOffset;

    public ScrollableTerritoryAnchorList(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            OrganizationDashboardPayload payload,
            String initialSelectedAnchorId,
            Consumer<String> selectedAnchorChanged
    ) {
        super(frame, x, y, width, height, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);

        this.frame = frame;
        this.payload = payload;
        this.selectedAnchorId = initialSelectedAnchorId == null ? "" : initialSelectedAnchorId;
        this.selectedAnchorChanged = selectedAnchorChanged;
        this.rowsHost = new RenderableElement(frame, 0, 0);

        rangeText = new UiText(frame, 8, height - 17, width - 74, 10,
                "", GuildEngineTheme.TEXT_MUTED, 0.60f);

        addChild(rowsHost);
        addChild(rangeText);
        addChild(new UiButton(frame, width - 57, height - 22, 22, 17, Component.translatable("gui.guildengine.control.up"), this::scrollUp));
        addChild(new UiButton(frame, width - 29, height - 22, 22, 17, Component.translatable("gui.guildengine.control.down"), this::scrollDown));

        addEventListener(EasyEvents.GLOBAL_MOUSE_SCROLL_EVENT, this::onMouseScrolled);
        rebuildRows();
    }

    private void onMouseScrolled(EasyEvent event) {
        if (!(event instanceof EasyMouseEvent mouseEvent)
                || !isPointBounded(mouseEvent.getMouseX(), mouseEvent.getMouseY())) {
            return;
        }

        if (mouseEvent.getScrollY() > 0.0D) {
            scrollUp();
        } else if (mouseEvent.getScrollY() < 0.0D) {
            scrollDown();
        }
    }

    private void scrollUp() {
        if (scrollOffset > 0) {
            scrollOffset--;
            rebuildRows();
        }
    }

    private void scrollDown() {
        if (scrollOffset < maximumScrollOffset()) {
            scrollOffset++;
            rebuildRows();
        }
    }

    private void selectAnchor(String anchorId) {
        selectedAnchorId = anchorId;
        selectedAnchorChanged.accept(anchorId);
        rebuildRows();
    }

    private void rebuildRows() {
        rowsHost.removeChildren();

        int size = payload.territoryAnchors().size();
        int end = Math.min(size, scrollOffset + VISIBLE_ROWS);

        if (size == 0) {
            rowsHost.addChild(new UiText(frame, 8, 13, getWidth() - 16, 12,
                    Component.translatable("gui.guildengine.territory.no_standards"), GuildEngineTheme.TEXT_MUTED, 0.69f));
            rangeText.setText(Component.literal(""));
            return;
        }

        for (int index = scrollOffset; index < end; index++) {
            addRow(payload.territoryAnchors().get(index));
        }

        rangeText.setText(Component.translatable("gui.guildengine.page_count", scrollOffset + 1, size));
    }

    private void addRow(OrganizationDashboardPayload.TerritoryAnchorView anchor) {
        boolean selected = anchor.anchorId().equals(selectedAnchorId);
        UiSurface row = new UiSurface(frame, 6, 5, getWidth() - 12, 28,
                selected ? GuildEngineTheme.PANEL_HOVERED : GuildEngineTheme.PANEL,
                selected ? GuildEngineTheme.GOLD_DARK : GuildEngineTheme.BORDER);

        row.addChild(new UiText(frame, 7, 5, 88, 10,
                anchor.displayName(), selected ? GuildEngineTheme.GOLD : GuildEngineTheme.TEXT_PRIMARY, 0.64f));
        row.addChild(new UiText(frame, 7, 16, 90, 9,
                Component.translatable("gui.guildengine.territory.list.location", anchor.tier(), anchor.x(), anchor.z()),
                GuildEngineTheme.TEXT_MUTED, 0.53f));
        row.addChild(new UiButton(frame, getWidth() - 83, 5, 62, 18,
                Component.translatable(selected ? "gui.guildengine.territory.selected" : "gui.guildengine.territory.manage"), () -> selectAnchor(anchor.anchorId())));

        rowsHost.addChild(row);
    }

    private int maximumScrollOffset() {
        return Math.max(0, payload.territoryAnchors().size() - VISIBLE_ROWS);
    }
}
