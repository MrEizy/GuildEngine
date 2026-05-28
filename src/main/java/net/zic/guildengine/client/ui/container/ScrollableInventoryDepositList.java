package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.List;

public final class ScrollableInventoryDepositList extends UiSurface {

    private static final int VISIBLE_ROWS = 5;

    private final UIFrame frame;
    private final List<OrganizationDashboardPayload.TreasuryStackView> stacks;
    private final RenderableElement rowsHost;
    private final UiText rangeText;

    private int scrollOffset;

    public ScrollableInventoryDepositList(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            List<OrganizationDashboardPayload.TreasuryStackView> stacks
    ) {
        super(frame, x, y, width, height, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);

        this.frame = frame;
        this.stacks = List.copyOf(stacks);
        this.rowsHost = new RenderableElement(frame, 0, 0);

        addChild(new UiText(
                frame, 10, 8, width - 20, 11,
                Component.translatable("gui.guildengine.treasury.inventory"),
                GuildEngineTheme.GOLD_MUTED, 0.74f
        ));

        rangeText = new UiText(frame, 10, height - 21, 82, 10,
                "", GuildEngineTheme.TEXT_MUTED, 0.65f);

        addChild(rowsHost);
        addChild(rangeText);
        addChild(new UiButton(frame, width - 62, height - 25, 24, 17, Component.translatable("gui.guildengine.control.up"), this::scrollUp));
        addChild(new UiButton(frame, width - 32, height - 25, 24, 17, Component.translatable("gui.guildengine.control.down"), this::scrollDown));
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

    private void rebuildRows() {
        rowsHost.removeChildren();

        int end = Math.min(stacks.size(), scrollOffset + VISIBLE_ROWS);
        int y = 26;

        if (stacks.isEmpty()) {
            rowsHost.addChild(new UiText(
                    frame, 10, 37, getWidth() - 20, 12,
                    Component.translatable("gui.guildengine.treasury.inventory_empty"),
                    GuildEngineTheme.TEXT_MUTED, 0.72f
            ));
        }

        for (int index = scrollOffset; index < end; index++) {
            OrganizationDashboardPayload.TreasuryStackView stack = stacks.get(index);

            UiSurface row = new UiSurface(
                    frame, 8, y, getWidth() - 16, 25,
                    GuildEngineTheme.PANEL, GuildEngineTheme.BORDER
            );

            row.addChild(new UiText(
                    frame, 7, 6, 112, 11,
                    Component.translatable("gui.guildengine.treasury.stack", shorten(stack.displayName(), 17), stack.count()),
                    GuildEngineTheme.TEXT_PRIMARY, 0.61f
            ));

            row.addChild(new UiButton(
                    frame, 132, 3, 75, 19,
                    Component.translatable("gui.guildengine.treasury.deposit"),
                    () -> ClientPacketDistributor.sendToServer(
                            DashboardActionPayload.depositTreasuryStack(stack.slot())
                    )
            ));

            rowsHost.addChild(row);
            y += 28;
        }

        if (stacks.isEmpty()) {
            rangeText.setText(Component.literal(""));
        } else {
            rangeText.setText(Component.translatable("gui.guildengine.pagination", scrollOffset + 1, end, stacks.size()));
        }
    }

    private int maximumScrollOffset() {
        return Math.max(0, stacks.size() - VISIBLE_ROWS);
    }

    private static String shorten(String value, int length) {
        return value.length() <= length ? value : value.substring(0, length - 2) + "..";
    }
}
