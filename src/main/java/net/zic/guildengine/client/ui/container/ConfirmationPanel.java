package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.ConfirmationAction;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.dashboard.DashboardPanel;
import net.zic.guildengine.client.ui.widgets.GEConfirmDialog;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class ConfirmationPanel extends DashboardPanel {

    public ConfirmationPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            ConfirmationAction action,
            Runnable cancel
    ) {
        super(frame);

        boolean disband = action == ConfirmationAction.DISBAND;
        Component title = Component.translatable(disband
                ? "gui.guildengine.confirm.disband_title"
                : "gui.guildengine.confirm.leave_title", payload.organizationName());
        Component body = Component.translatable(disband
                ? "gui.guildengine.confirm.disband_body"
                : "gui.guildengine.confirm.leave_body");
        Component confirmLabel = Component.translatable(disband
                ? "gui.guildengine.confirm.disband"
                : "gui.guildengine.confirm.leave");

        addChild(new GEConfirmDialog(
                frame,
                105,
                51,
                425,
                title,
                body.copy().append(Component.literal(" ")).append(Component.translatable("gui.guildengine.confirm.warning")),
                Component.translatable("gui.guildengine.cancel"),
                confirmLabel,
                cancel,
                () -> ClientPacketDistributor.sendToServer(
                        disband
                                ? DashboardActionPayload.disbandOrganization()
                                : DashboardActionPayload.leaveOrganization()
                )
        ));
    }
}
