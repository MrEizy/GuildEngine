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

            addChild(new ScrollableTreasuryStackList(
                    frame,
                    18,
                    59,
                    360,
                    184,
                    payload.treasuryStacks(),
                    payload.viewerCanWithdrawTreasury()
            ));
        } else {
            UiSurface storageLocked = new UiSurface(
                    frame, 18, 59, 360, 184, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER
            );
            storageLocked.addChild(new UiText(
                    frame, 10, 8, 340, 11,
                    Component.translatable("gui.guildengine.treasury.storage"),
                    GuildEngineTheme.GOLD_MUTED, 0.74f
            ));
            storageLocked.addChild(new UiText(
                    frame, 10, 38, 330, 30,
                    Component.translatable("gui.guildengine.treasury.no_view_permission"),
                    GuildEngineTheme.TEXT_MUTED, 0.74f
            ));
            addChild(storageLocked);
        }

        if (payload.viewerCanDepositTreasury()) {
            addChild(new ScrollableInventoryDepositList(
                    frame,
                    392,
                    59,
                    224,
                    184,
                    payload.inventoryStacks()
            ));
        } else {
            UiSurface depositLocked = new UiSurface(
                    frame, 392, 59, 224, 184, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER
            );
            depositLocked.addChild(new UiText(
                    frame, 10, 8, 204, 11,
                    Component.translatable("gui.guildengine.treasury.inventory"),
                    GuildEngineTheme.GOLD_MUTED, 0.74f
            ));
            depositLocked.addChild(new UiText(
                    frame, 10, 38, 204, 30,
                    Component.translatable("gui.guildengine.treasury.no_deposit_permission"),
                    GuildEngineTheme.TEXT_MUTED, 0.72f
            ));
            addChild(depositLocked);
        }
    }
}
