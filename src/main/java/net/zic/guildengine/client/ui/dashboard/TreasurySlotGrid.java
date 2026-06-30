package net.zic.guildengine.client.ui.dashboard;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.widgets.TreasuryItemSlotButton;
import net.zic.guildengine.client.ui.widgets.GEScrollList;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TreasurySlotGrid extends GEScrollList {

    private static final int MIN_COLUMNS  = 9;
    private static final int VISIBLE_ROWS = 4;
    private static final int SLOT_SIZE = 22;
    private static final int SLOT_PITCH = 24;

    private final int capacity;
    private final int columns;
    private final boolean compactView;
    private final List<OrganizationDashboardPayload.TreasuryStackView> compactStacks;
    private final TreasuryTransferSource source;
    private final boolean canTransfer;
    private final TreasuryTransferPanel transferPanel;
    private final Map<Integer, OrganizationDashboardPayload.TreasuryStackView> stacksBySlot;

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
        super(
                frame,
                x,
                y,
                width,
                height,
                GuildEngineTheme.PANEL_RAISED,
                GuildEngineTheme.BORDER,
                VISIBLE_ROWS,
                25,
                SLOT_PITCH,
                Anchor.START
        );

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

        addTitle(10, 8, width - 20, title);
        addRangeText(10, height - 20, width - 88, 10, 0.62f);
        if (totalRows() > VISIBLE_ROWS) {
            addScrollButtons(width - 62, height - 21, 24, 17, width - 32, height - 21);
        }
        rebuildRows();
    }

    @Override
    protected int entryCount() {
        return totalRows();
    }

    @Override
    protected void updateRange(int startInclusive, int endExclusive, int total) {
        int firstSlot = startInclusive * columns;
        int lastSlotExclusive = Math.min(capacity, firstSlot + columns * VISIBLE_ROWS);

        if (capacity == 0) {
            updateRangeText(Component.translatable("gui.guildengine.treasury.category.empty"));
        } else if (compactView) {
            updateRangeText(Component.translatable(
                    "gui.guildengine.treasury.item_range",
                    firstSlot + 1,
                    lastSlotExclusive,
                    capacity
            ));
        } else {
            updateRangeText(Component.translatable(
                    "gui.guildengine.treasury.slot_range",
                    firstSlot + 1,
                    lastSlotExclusive,
                    capacity
            ));
        }
    }

    @Override
    protected void updateRangeForEmpty() {
        updateRangeText(Component.translatable("gui.guildengine.treasury.category.empty"));
    }

    @Override
    protected void addRow(int rowIndex, int y) {
        int rowFirstSlot = rowIndex * columns;
        int rowLastSlotExclusive = Math.min(capacity, rowFirstSlot + columns);

        for (int slot = rowFirstSlot; slot < rowLastSlotExclusive; slot++) {
            int column = slot - rowFirstSlot;
            int slotX = 10 + column * SLOT_PITCH;
            OrganizationDashboardPayload.TreasuryStackView stack = stackAt(slot);
            rowsHost.addChild(new TreasuryItemSlotButton(
                    frame,
                    slotX,
                    y,
                    SLOT_SIZE,
                    stack,
                    stack == null ? null : () -> selectStack(stack),
                    stack == null ? null : () -> quickTransferStack(stack)
            ));
        }
    }

    private void updateRangeText(Component text) {
        setRangeText(text);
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
        return capacity == 0 ? 0 : (capacity + columns - 1) / columns;
    }
}
