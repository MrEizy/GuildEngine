package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.core.GuildLayout;
import net.zic.guildengine.client.ui.element.UiText;

public abstract class GEScrollList extends GEPanel {

    public enum Anchor {
        START,
        END
    }

    protected final UIFrame frame;
    protected final RenderableElement rowsHost;

    private final int visibleRows;
    private final int rowStartY;
    private final int rowPitch;
    private final Anchor anchor;
    private UiText rangeText;
    private int emptyTextY = 32;

    protected int scrollOffset;

    protected GEScrollList(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            int backgroundColor,
            int borderColor,
            int visibleRows,
            int rowStartY,
            int rowPitch,
            Anchor anchor
    ) {
        super(frame, x, y, width, height, backgroundColor, borderColor);
        this.frame = frame;
        this.visibleRows = Math.max(1, visibleRows);
        this.rowStartY = rowStartY;
        this.rowPitch = Math.max(1, rowPitch);
        this.anchor = anchor == null ? Anchor.START : anchor;
        this.rowsHost = new RenderableElement(frame, 0, 0);

        addEventListener(EasyEvents.GLOBAL_MOUSE_SCROLL_EVENT, this::onMouseScrolled);
        addChild(rowsHost);
    }

    protected abstract int entryCount();

    protected abstract void addRow(int index, int y);

    protected Component emptyMessage() {
        return Component.empty();
    }

    protected Component rangeMessage(int startInclusive, int endExclusive, int total) {
        return Component.translatable("gui.guildengine.pagination", startInclusive + 1, endExclusive, total);
    }

    protected final UiText addTitle(int x, int y, int width, Component title) {
        UiText text = new UiText(frame, x, y, width, 11, title, GuildEngineTheme.TEXT_MUTED, 0.74f);
        addChild(text);
        return text;
    }

    protected final UiText addRangeText(int x, int y, int width, int height, float scale) {
        rangeText = new UiText(frame, x, y, width, height, "", GuildEngineTheme.TEXT_MUTED, scale);
        addChild(rangeText);
        return rangeText;
    }

    protected final void setEmptyTextY(int emptyTextY) {
        this.emptyTextY = emptyTextY;
    }

    protected final void addScrollButtons(int upX, int upY, int buttonWidth, int buttonHeight, int downX, int downY) {
        addChild(new GEButton(frame, upX, upY, buttonWidth, buttonHeight,
                Component.translatable("gui.guildengine.control.up"), this::scrollUp));
        addChild(new GEButton(frame, downX, downY, buttonWidth, buttonHeight,
                Component.translatable("gui.guildengine.control.down"), this::scrollDown));
    }

    protected final void rebuildRows() {
        clampScrollOffset();
        rowsHost.removeChildren();

        int total = entryCount();
        if (total <= 0) {
            Component empty = emptyMessage();
            if (empty != null && !empty.getString().isEmpty()) {
                rowsHost.addChild(new UiText(
                        frame,
                        6,
                        emptyTextY,
                        getWidth() - 12,
                        14,
                        empty,
                        GuildEngineTheme.TEXT_MUTED,
                        0.88f
                ));
            }
            updateRangeForEmpty();
            return;
        }

        int start = firstVisibleIndex(total);
        int end = Math.min(total, start + visibleRows);
        int y = rowStartY;

        for (int index = start; index < end; index++) {
            addRow(index, y);
            y += rowPitch;
        }

        updateRange(start, end, total);
    }

    protected void updateRange(int startInclusive, int endExclusive, int total) {
        setRangeText(rangeMessage(startInclusive, endExclusive, total));
    }

    protected void updateRangeForEmpty() {
        setRangeText(Component.empty());
    }

    protected final void setRangeText(Component text) {
        if (rangeText != null) {
            rangeText.setText(text == null ? Component.empty() : text);
        }
    }

    protected final int visibleRows() {
        return visibleRows;
    }

    protected final int maximumScrollOffset() {
        return Math.max(0, entryCount() - visibleRows);
    }

    protected final void scrollUp() {
        int next = anchor == Anchor.START ? scrollOffset - 1 : scrollOffset + 1;
        setScrollOffset(next);
    }

    protected final void scrollDown() {
        int next = anchor == Anchor.START ? scrollOffset + 1 : scrollOffset - 1;
        setScrollOffset(next);
    }

    public final void scrollToLatest() {
        setScrollOffset(anchor == Anchor.END ? 0 : maximumScrollOffset());
    }

    protected final void scrollToStart() {
        setScrollOffset(0);
    }

    protected final boolean isAtLatest() {
        return anchor == Anchor.END ? scrollOffset == 0 : scrollOffset >= maximumScrollOffset();
    }

    protected final void ensureIndexVisible(int index) {
        if (index < 0 || index >= entryCount()) {
            return;
        }

        if (anchor == Anchor.START) {
            if (index < scrollOffset) {
                scrollOffset = index;
            } else if (index >= scrollOffset + visibleRows) {
                scrollOffset = index - visibleRows + 1;
            }
        } else {
            int total = entryCount();
            int start = firstVisibleIndex(total);
            int end = Math.min(total, start + visibleRows);
            if (index < start) {
                scrollOffset = Math.max(0, total - index - visibleRows);
            } else if (index >= end) {
                scrollOffset = Math.max(0, total - index - 1);
            }
        }

        clampScrollOffset();
    }

    protected final void setScrollOffset(int offset) {
        int next = GuildLayout.clamp(offset, 0, maximumScrollOffset());
        if (next != scrollOffset) {
            scrollOffset = next;
            rebuildRows();
        }
    }

    private void clampScrollOffset() {
        scrollOffset = GuildLayout.clamp(scrollOffset, 0, maximumScrollOffset());
    }

    private int firstVisibleIndex(int total) {
        if (anchor == Anchor.START) {
            return GuildLayout.clamp(scrollOffset, 0, Math.max(0, total - 1));
        }

        return Math.max(0, total - scrollOffset - visibleRows);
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
}
