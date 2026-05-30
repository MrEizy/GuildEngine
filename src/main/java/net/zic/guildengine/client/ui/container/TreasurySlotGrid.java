package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.TreasuryItemSlotButton;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TreasurySlotGrid extends AbstractScrollableSurface {

    private static final int MIN_COLUMNS  = 9;
    private static final int VISIBLE_ROWS = 4;
    private static final int SLOT_SIZE = 22;
    private static final int SLOT_PITCH = 24;

    private final UIFrame frame;
    private final int capacity;
    private final int columns;
    private final boolean compactView;
    private final List<OrganizationDashboardPayload.TreasuryStackView> compactStacks;
    private final TreasuryTransferSource source;
    private final boolean canTransfer;
    private final TreasuryTransferPanel transferPanel;
    private final Map<Integer, OrganizationDashboardPayload.TreasuryStackView> stacksBySlot;
    private final RenderableElement slotHost;
    private final UiText rangeText;

    public TreasurySlotGrid(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            Component title,
            int capacity,
            List<OrganizationDashboardPayload.TreasuryStackView> stacks,
            TreasuryTransferSource source,
            boolean canTransfer,
            TreasuryTransferPanel transferPanel,
            boolean compactView
    ) {
        super(frame, x, y, width, height, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);
        this.frame = frame;
        this.compactView = compactView;
        this.compactStacks = List.copyOf(stacks);
        this.capacity = compactView ? this.compactStacks.size() : Math.max(0, capacity);
        this.columns = Math.max(MIN_COLUMNS, (width - 20) / SLOT_PITCH);
        this.source = source;
        this.canTransfer = canTransfer;
        this.transferPanel = transferPanel;
        this.stacksBySlot = new HashMap<>();
        for (OrganizationDashboardPayload.TreasuryStackView stack : stacks) {
            if (stack.slot() >= 0 && stack.slot() < this.capacity) {
                stacksBySlot.put(stack.slot(), stack);
            }
        }
        this.slotHost = new RenderableElement(frame, 0, 0);
        this.rangeText = new UiText(frame, 10, height - 20, width - 88, 10, "", GuildEngineTheme.TEXT_MUTED, 0.62f);

        addChild(new UiText(frame, 10, 8, width - 20, 11, title, GuildEngineTheme.GOLD_MUTED, 0.74f));
        addChild(slotHost);
        addChild(rangeText);
        if (totalRows() > VISIBLE_ROWS) {
            addChild(new UiButton(frame, width - 62, height - 21, 24, 17, Component.translatable("gui.guildengine.control.up"), this::scrollUp));
            addChild(new UiButton(frame, width - 32, height - 21, 24, 17, Component.translatable("gui.guildengine.control.down"), this::scrollDown));
        }
        rebuildSlots();
    }

    @Override
    protected void refreshScrolledContent() {
        rebuildSlots();
    }

    @Override
    protected int maximumScrollOffset() {
        return Math.max(0, totalRows() - VISIBLE_ROWS);
    }

    private void rebuildSlots() {
        slotHost.removeChildren();
        int firstSlot = scrollOffset * columns;
        int lastSlotExclusive = Math.min(capacity, firstSlot + columns * VISIBLE_ROWS);

        for (int slot = firstSlot; slot < lastSlotExclusive; slot++) {
            int visibleIndex = slot - firstSlot;
            int slotX = 10 + (visibleIndex % columns) * SLOT_PITCH;
            int slotY = 25 + (visibleIndex / columns) * SLOT_PITCH;
            OrganizationDashboardPayload.TreasuryStackView stack = stackAt(slot);
            TreasuryItemSlotButton button = new TreasuryItemSlotButton(
                    frame,
                    slotX,
                    slotY,
                    SLOT_SIZE,
                    stack,
                    stack == null ? null : () -> selectStack(stack),
                    stack == null ? null : () -> quickTransferStack(stack)
            );
            slotHost.addChild(button);
        }

        if (capacity == 0) {
            rangeText.setText(Component.translatable("gui.guildengine.treasury.category.empty"));
        } else if (compactView) {
            rangeText.setText(Component.translatable(
                    "gui.guildengine.treasury.item_range",
                    firstSlot + 1,
                    lastSlotExclusive,
                    capacity
            ));
        } else {
            rangeText.setText(Component.translatable(
                    "gui.guildengine.treasury.slot_range",
                    firstSlot + 1,
                    lastSlotExclusive,
                    capacity
            ));
        }
    }

    private OrganizationDashboardPayload.TreasuryStackView stackAt(int slot) {
        return compactView ? compactStacks.get(slot) : stacksBySlot.get(slot);
    }

    private void selectStack(OrganizationDashboardPayload.TreasuryStackView stack) {
        transferPanel.select(stack, source, canTransfer);
    }

    private void quickTransferStack(OrganizationDashboardPayload.TreasuryStackView stack) {
        transferPanel.quickTransfer(stack, source, canTransfer);
    }

    private int totalRows() {
        return (capacity + columns - 1) / columns;
    }
}
