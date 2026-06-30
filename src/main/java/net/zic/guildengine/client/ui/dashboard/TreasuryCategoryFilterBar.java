package net.zic.guildengine.client.ui.dashboard;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.widgets.GEButton;
import net.zic.guildengine.client.ui.widgets.GEPanel;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.features.treasury.TreasuryCategoryCatalog;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class TreasuryCategoryFilterBar extends GEPanel {

    private static final int ARROW_WIDTH = 20;
    private static final int GAP = 4;

    private final UIFrame frame;
    private final List<CategoryOption> options;
    private final Consumer<String> selectionChanged;
    private final RenderableElement buttonHost;
    private String selectedCategoryId;
    private int scrollOffset;

    public TreasuryCategoryFilterBar(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            List<OrganizationDashboardPayload.TreasuryCategoryView> categories,
            String selectedCategoryId,
            Consumer<String> selectionChanged
    ) {
        super(frame, x, y, width, height, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);
        this.frame = frame;
        this.options = createOptions(categories);
        this.selectedCategoryId = selectedCategoryId;
        this.selectionChanged = selectionChanged;
        this.buttonHost = new RenderableElement(frame, 0, 0);

        addChild(buttonHost);
        rebuildButtons();
    }

    private void rebuildButtons() {
        buttonHost.removeChildren();

        int visibleCount = visibleCount();
        int maximumOffset = maximumOffset();
        scrollOffset = Math.max(0, Math.min(scrollOffset, maximumOffset));

        GEButton previous = new GEButton(frame, 4, 3, ARROW_WIDTH, getHeight() - 6, Component.literal("<"), this::previousPage);
        previous.setDisabled(scrollOffset <= 0);
        buttonHost.addChild(previous);

        int buttonWidth = buttonWidth(visibleCount);
        int firstX = ARROW_WIDTH + GAP + 4;
        int last = Math.min(options.size(), scrollOffset + visibleCount);
        for (int index = scrollOffset; index < last; index++) {
            CategoryOption option = options.get(index);
            int x = firstX + (index - scrollOffset) * (buttonWidth + GAP);
            GEButton button = new GEButton(
                    frame,
                    x,
                    3,
                    buttonWidth,
                    getHeight() - 6,
                    option.label(),
                    () -> select(option.id())
            );
            button.setDisabled(option.id().equals(selectedCategoryId));
            buttonHost.addChild(button);
        }

        GEButton next = new GEButton(frame, getWidth() - ARROW_WIDTH - 4, 3, ARROW_WIDTH, getHeight() - 6, Component.literal(">"), this::nextPage);
        next.setDisabled(scrollOffset >= maximumOffset);
        buttonHost.addChild(next);
    }

    private void select(String categoryId) {
        if (categoryId.equals(selectedCategoryId)) {
            return;
        }

        selectedCategoryId = categoryId;
        selectionChanged.accept(categoryId);
        rebuildButtons();
    }

    private void previousPage() {
        if (scrollOffset > 0) {
            scrollOffset--;
            rebuildButtons();
        }
    }

    private void nextPage() {
        if (scrollOffset < maximumOffset()) {
            scrollOffset++;
            rebuildButtons();
        }
    }

    private int visibleCount() {
        return Math.max(1, Math.min(options.size(), (getWidth() - ARROW_WIDTH * 2 - GAP * 4 - 8) / 76));
    }

    private int buttonWidth(int visibleCount) {
        int usableWidth = getWidth() - ARROW_WIDTH * 2 - GAP * 4 - 8;
        return Math.max(54, (usableWidth - GAP * Math.max(0, visibleCount - 1)) / visibleCount);
    }

    private int maximumOffset() {
        return Math.max(0, options.size() - visibleCount());
    }

    private static List<CategoryOption> createOptions(List<OrganizationDashboardPayload.TreasuryCategoryView> categories) {
        List<CategoryOption> options = new ArrayList<>();
        options.add(new CategoryOption(
                TreasuryCategoryCatalog.ALL_CATEGORY_ID,
                Component.translatable("gui.guildengine.treasury.category.all")
        ));

        for (OrganizationDashboardPayload.TreasuryCategoryView category : categories) {
            if (!category.id().isBlank() && !category.displayName().isBlank()) {
                options.add(new CategoryOption(category.id(), Component.literal(category.displayName())));
            }
        }

        options.add(new CategoryOption(
                TreasuryCategoryCatalog.OTHER_CATEGORY_ID,
                Component.translatable("gui.guildengine.treasury.category.other")
        ));
        return List.copyOf(options);
    }

    private record CategoryOption(String id, Component label) {
    }
}
