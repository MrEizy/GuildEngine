package net.zic.guildengine.network.payload.dashboard;

import net.zic.guildengine.config.Config;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TreasuryStackView;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.features.treasury.TreasuryCategoryCatalog;

public final class TreasuryPayloadBuilder implements DashboardPayloadBuilder {
    @Override
    public void build(DashboardPayloadContext context, DashboardPayloadDraft draft) {
        if (context.organization().isEmpty()
                || !Config.ENABLE_TREASURY.get()
                || !context.includeForPanel(DashboardPanelId.includesTreasury(context.panelId()))) {
            return;
        }

        var organization = context.organization().get();
        var treasury = context.services().treasury();
        draft.treasuryCapacity = treasury.capacityFor(organization);
        draft.viewerCanViewTreasury = treasury.canView(organization, context.player().getUUID());
        draft.viewerCanDepositTreasury = treasury.canDeposit(organization, context.player().getUUID());
        draft.viewerCanWithdrawTreasury = treasury.canWithdraw(organization, context.player().getUUID());

        if (draft.viewerCanViewTreasury) {
            draft.treasuryStacks = organization.treasury().occupiedSlots(draft.treasuryCapacity).stream()
                    .map(slot -> TreasuryStackView.from(
                            slot.slot(),
                            slot.stack(),
                            TreasuryCategoryCatalog.categoryIdFor(slot.stack())
                    ))
                    .toList();
        }

        if (draft.viewerCanDepositTreasury
                || organization.hasPermission(context.player().getUUID(), OrganizationPermission.ASSIGN_MISSIONS)) {
            draft.inventoryStacks = DashboardPayloadViews.createInventoryStackViews(context.player());
        }
    }
}
