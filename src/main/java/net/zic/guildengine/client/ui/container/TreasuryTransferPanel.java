package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.TreasuryItemSlotButton;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class TreasuryTransferPanel extends UiSurface {

    private final UIFrame frame;
    private final RenderableElement contentHost;

    public TreasuryTransferPanel(UIFrame frame, int x, int y, int width, int height) {
        super(frame, x, y, width, height, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);
        this.frame = frame;
        this.contentHost = new RenderableElement(frame, 0, 0);
        addChild(contentHost);
        clearSelection();
    }

    public void select(
            OrganizationDashboardPayload.TreasuryStackView stack,
            TreasuryTransferSource source,
            boolean canTransfer
    ) {
        contentHost.removeChildren();

        TreasuryItemSlotButton display = new TreasuryItemSlotButton(frame, 10, 10, 23, stack, null);
        display.setSelected(true);
        contentHost.addChild(display);

        contentHost.addChild(new UiText(
                frame, 42, 9, 270, 11,
                Component.translatable("gui.guildengine.treasury.selected_stack", stack.displayName(), stack.count()),
                GuildEngineTheme.TEXT_PRIMARY, 0.72f
        ));
        contentHost.addChild(new UiText(
                frame, 42, 25, 270, 10,
                Component.translatable(source == TreasuryTransferSource.STORAGE
                        ? "gui.guildengine.treasury.selected.storage"
                        : "gui.guildengine.treasury.selected.inventory"),
                GuildEngineTheme.TEXT_MUTED, 0.65f
        ));

        if (!canTransfer) {
            contentHost.addChild(new UiText(
                    frame, 325, 17, getWidth() - 337, 12,
                    Component.translatable(source == TreasuryTransferSource.STORAGE
                            ? "gui.guildengine.treasury.no_withdraw_permission"
                            : "gui.guildengine.treasury.no_deposit_permission"),
                    GuildEngineTheme.TEXT_MUTED, 0.64f
            ));
            return;
        }

        contentHost.addChild(new UiText(
                frame, 323, 17, 74, 11,
                Component.translatable(source == TreasuryTransferSource.STORAGE
                        ? "gui.guildengine.treasury.withdraw"
                        : "gui.guildengine.treasury.deposit"),
                GuildEngineTheme.GOLD_MUTED, 0.65f
        ));
        contentHost.addChild(transferButton(397, Component.translatable("gui.guildengine.treasury.amount.one"), stack, source, 1));
        contentHost.addChild(transferButton(
                441,
                Component.translatable("gui.guildengine.treasury.amount.half"),
                stack,
                source,
                Math.max(1, (stack.count() + 1) / 2)
        ));
        contentHost.addChild(transferButton(
                497,
                Component.translatable("gui.guildengine.treasury.amount.stack"),
                stack,
                source,
                stack.count()
        ));
    }

    public void clearSelection() {
        contentHost.removeChildren();
        contentHost.addChild(new UiText(
                frame, 12, 11, getWidth() - 24, 12,
                Component.translatable("gui.guildengine.treasury.select_stack"),
                GuildEngineTheme.TEXT_MUTED, 0.72f
        ));
        contentHost.addChild(new UiText(
                frame, 12, 26, getWidth() - 24, 10,
                Component.translatable("gui.guildengine.treasury.shift_hint"),
                GuildEngineTheme.TEXT_DARK, 0.62f
        ));
    }

    public void quickTransfer(
            OrganizationDashboardPayload.TreasuryStackView stack,
            TreasuryTransferSource source,
            boolean canTransfer
    ) {
        if (canTransfer) {
            sendTransfer(stack, source, stack.count());
        } else {
            select(stack, source, false);
        }
    }

    private UiButton transferButton(
            int x,
            Component label,
            OrganizationDashboardPayload.TreasuryStackView stack,
            TreasuryTransferSource source,
            int amount
    ) {
        return new UiButton(
                frame,
                x,
                11,
                42,
                22,
                label,
                () -> sendTransfer(stack, source, amount)
        );
    }

    private static void sendTransfer(
            OrganizationDashboardPayload.TreasuryStackView stack,
            TreasuryTransferSource source,
            int amount
    ) {
        if (source == TreasuryTransferSource.STORAGE) {
            ClientPacketDistributor.sendToServer(
                    DashboardActionPayload.withdrawTreasuryStack(stack.slot(), amount)
            );
        } else {
            ClientPacketDistributor.sendToServer(
                    DashboardActionPayload.depositTreasuryStack(stack.slot(), amount)
            );
        }
    }
}
