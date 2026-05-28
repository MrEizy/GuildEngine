package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.ConfirmationAction;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class ConfirmationPanel extends UiSurface {

    public ConfirmationPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            ConfirmationAction action,
            Runnable cancel
    ) {
        super(
                frame,
                8,
                84,
                GuildEngineTheme.DASHBOARD_WIDTH - 16,
                258,
                GuildEngineTheme.PANEL,
                GuildEngineTheme.BORDER
        );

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

        UiSurface dialog = new UiSurface(
                frame,
                105,
                51,
                425,
                148,
                GuildEngineTheme.PANEL_RAISED,
                GuildEngineTheme.BORDER_BRIGHT
        );

        dialog.addChild(new UiText(
                frame,
                22,
                20,
                380,
                18,
                title,
                GuildEngineTheme.DANGER,
                1.25f
        ));

        dialog.addChild(new UiText(
                frame,
                22,
                54,
                380,
                14,
                body,
                GuildEngineTheme.TEXT_MUTED,
                0.84f
        ));

        dialog.addChild(new UiText(
                frame,
                22,
                75,
                380,
                12,
                Component.translatable("gui.guildengine.confirm.warning"),
                GuildEngineTheme.TEXT_MUTED,
                0.76f
        ));

        dialog.addChild(new UiButton(
                frame,
                205,
                105,
                86,
                24,
                Component.translatable("gui.guildengine.cancel"),
                cancel
        ));

        UiButton confirm = new UiButton(
                frame,
                302,
                105,
                101,
                24,
                confirmLabel,
                () -> ClientPacketDistributor.sendToServer(
                        disband
                                ? DashboardActionPayload.disbandOrganization()
                                : DashboardActionPayload.leaveOrganization()
                )
        );
        confirm.setDanger(true);
        dialog.addChild(confirm);

        addChild(dialog);
    }
}
