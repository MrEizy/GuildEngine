package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.treasury.TreasuryCategoryCatalog;

import java.util.List;

public final class TreasuryPanel extends UiSurface {

    private final UIFrame frame;
    private final OrganizationDashboardPayload payload;
    private final TreasuryTransferPanel transferPanel;
    private final RenderableElement gridHost;
    private String selectedCategoryId = TreasuryCategoryCatalog.ALL_CATEGORY_ID;

    public TreasuryPanel(UIFrame frame, OrganizationDashboardPayload payload) {
        super(
                frame,
                8,
                84,
                GuildEngineTheme.DASHBOARD_WIDTH - 16,
                258,
                GuildEngineTheme.PANEL,
                GuildEngineTheme.BORDER
        );
        this.frame = frame;
        this.payload = payload;
        this.transferPanel = new TreasuryTransferPanel(frame, 18, 207, 598, 39);
        this.gridHost = new RenderableElement(frame, 0, 0);

        addChild(new UiText(
                frame, 18, 15, 245, 18,
                Component.translatable("gui.guildengine.treasury.title"),
                GuildEngineTheme.GOLD, 1.4f
        ));

        if (!payload.hasOrganization()) {
            addChild(new UiText(
                    frame, 18, 49, 420, 14,
                    Component.translatable("gui.guildengine.treasury.no_organization", payload.singularName()),
                    GuildEngineTheme.TEXT_MUTED, 0.88f
            ));
            return;
        }

        if (!payload.featureEnabled(OrganizationDashboardPayload.FEATURE_TREASURY)) {
            addChild(new UiText(
                    frame, 18, 49, 460, 14,
                    Component.translatable("gui.guildengine.treasury.disabled"),
                    GuildEngineTheme.TEXT_MUTED, 0.88f
            ));
            return;
        }

        addChild(gridHost);
        addChild(transferPanel);
        addChild(new TreasuryCategoryFilterBar(
                frame,
                230,
                36,
                386,
                20,
                payload.treasuryCategories(),
                selectedCategoryId,
                this::selectCategory
        ));
        rebuildGrids();
    }

    private void rebuildGrids() {
        gridHost.removeChildren();
        boolean compactView = !TreasuryCategoryCatalog.ALL_CATEGORY_ID.equals(selectedCategoryId);

        if (payload.viewerCanViewTreasury()) {
            gridHost.addChild(new UiText(
                    frame, 19, 39, 205, 11,
                    Component.translatable(
                            "gui.guildengine.treasury.capacity",
                            payload.treasuryStacks().size(),
                            payload.treasuryCapacity()
                    ),
                    GuildEngineTheme.TEXT_MUTED, 0.76f
            ));

            gridHost.addChild(new TreasurySlotGrid(
                    frame,
                    18,
                    58,
                    294,
                    142,
                    Component.translatable("gui.guildengine.treasury.storage"),
                    payload.treasuryCapacity(),
                    filtered(payload.treasuryStacks()),
                    TreasuryTransferSource.STORAGE,
                    payload.viewerCanWithdrawTreasury(),
                    transferPanel,
                    compactView
            ));
        } else {
            addLockedPanel(
                    gridHost,
                    frame,
                    18,
                    294,
                    Component.translatable("gui.guildengine.treasury.storage"),
                    Component.translatable("gui.guildengine.treasury.no_view_permission")
            );
        }

        if (payload.viewerCanDepositTreasury()) {
            gridHost.addChild(new TreasurySlotGrid(
                    frame,
                    322,
                    58,
                    294,
                    142,
                    Component.translatable("gui.guildengine.treasury.inventory"),
                    payload.inventoryCapacity(),
                    filtered(payload.inventoryStacks()),
                    TreasuryTransferSource.INVENTORY,
                    true,
                    transferPanel,
                    compactView
            ));
        } else {
            addLockedPanel(
                    gridHost,
                    frame,
                    322,
                    294,
                    Component.translatable("gui.guildengine.treasury.inventory"),
                    Component.translatable("gui.guildengine.treasury.no_deposit_permission")
            );
        }
    }

    private void selectCategory(String categoryId) {
        selectedCategoryId = categoryId;
        transferPanel.clearSelection();
        rebuildGrids();
    }

    private List<OrganizationDashboardPayload.TreasuryStackView> filtered(List<OrganizationDashboardPayload.TreasuryStackView> stacks) {
        if (TreasuryCategoryCatalog.ALL_CATEGORY_ID.equals(selectedCategoryId)) {
            return stacks;
        }

        return stacks.stream()
                .filter(stack -> selectedCategoryId.equals(stack.categoryId()))
                .toList();
    }

    private void addLockedPanel(
            RenderableElement host,
            UIFrame frame,
            int x,
            int width,
            Component title,
            Component message
    ) {
        UiSurface locked = new UiSurface(
                frame, x, 58, width, 142, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER
        );
        locked.addChild(new UiText(
                frame, 10, 8, width - 20, 11,
                title,
                GuildEngineTheme.GOLD_MUTED, 0.74f
        ));
        locked.addChild(new UiText(
                frame, 10, 38, width - 20, 30,
                message,
                GuildEngineTheme.TEXT_MUTED, 0.72f
        ));
        host.addChild(locked);
    }
}
