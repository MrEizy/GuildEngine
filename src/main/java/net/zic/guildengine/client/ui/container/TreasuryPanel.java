package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class TreasuryPanel extends UiSurface {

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

        TreasuryTransferPanel transferPanel = new TreasuryTransferPanel(frame, 18, 199, 598, 44);
        addChild(transferPanel);

        if (payload.viewerCanViewTreasury()) {
            addChild(new UiText(
                    frame, 19, 39, 350, 11,
                    Component.translatable(
                            "gui.guildengine.treasury.capacity",
                            payload.treasuryStacks().size(),
                            payload.treasuryCapacity()
                    ),
                    GuildEngineTheme.TEXT_MUTED, 0.76f
            ));

            addChild(new TreasurySlotGrid(
                    frame,
                    18,
                    59,
                    294,
                    132,
                    Component.translatable("gui.guildengine.treasury.storage"),
                    payload.treasuryCapacity(),
                    payload.treasuryStacks(),
                    TreasuryTransferSource.STORAGE,
                    payload.viewerCanWithdrawTreasury(),
                    transferPanel
            ));
        } else {
            addLockedPanel(
                    frame,
                    18,
                    294,
                    Component.translatable("gui.guildengine.treasury.storage"),
                    Component.translatable("gui.guildengine.treasury.no_view_permission")
            );
        }

        if (payload.viewerCanDepositTreasury()) {
            addChild(new TreasurySlotGrid(
                    frame,
                    322,
                    59,
                    294,
                    132,
                    Component.translatable("gui.guildengine.treasury.inventory"),
                    payload.inventoryCapacity(),
                    payload.inventoryStacks(),
                    TreasuryTransferSource.INVENTORY,
                    true,
                    transferPanel
            ));
        } else {
            addLockedPanel(
                    frame,
                    322,
                    294,
                    Component.translatable("gui.guildengine.treasury.inventory"),
                    Component.translatable("gui.guildengine.treasury.no_deposit_permission")
            );
        }
    }

    private void addLockedPanel(
            UIFrame frame,
            int x,
            int width,
            Component title,
            Component message
    ) {
        UiSurface locked = new UiSurface(
                frame, x, 59, width, 132, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER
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
        addChild(locked);
    }
}
