package net.zic.guildengine.client.ui.dashboard;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.widgets.GEButton;
import net.zic.guildengine.client.ui.widgets.GEText;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.client.ui.widgets.GEPanel;

public final class InvitationsPanel extends DashboardPanel {

    public InvitationsPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload
    ) {
        super(frame);

        addChild(new GEText(
                frame,
                18,
                16,
                280,
                18,
                Component.translatable("gui.guildengine.invites.title"),
                GuildEngineTheme.GOLD,
                1.4f
        ));

        addChild(new GEText(
                frame,
                18,
                39,
                410,
                12,
                Component.translatable("gui.guildengine.invites.description"),
                GuildEngineTheme.TEXT_MUTED,
                0.84f
        ));

        if (payload.receivedInvitations().isEmpty()) {
            addChild(new GEText(
                    frame,
                    18,
                    84,
                    300,
                    14,
                    Component.translatable("gui.guildengine.invites.empty"),
                    GuildEngineTheme.TEXT_MUTED,
                    0.95f
            ));

            return;
        }

        int y = 67;
        int visibleInvitations = Math.min(payload.receivedInvitations().size(), 5);

        for (int index = 0; index < visibleInvitations; index++) {
            OrganizationDashboardPayload.ReceivedInvitationView invitation =
                    payload.receivedInvitations().get(index);

            GEPanel row = new GEPanel(
                    frame,
                    18,
                    y,
                    598,
                    34,
                    GuildEngineTheme.PANEL_RAISED,
                    GuildEngineTheme.BORDER
            );

            row.addChild(new GEText(
                    frame,
                    12,
                    12,
                    300,
                    12,
                    invitation.organizationName(),
                    GuildEngineTheme.TEXT_PRIMARY,
                    0.94f
            ));

            row.addChild(new GEButton(
                    frame,
                    413,
                    7,
                    78,
                    21,
                    Component.translatable("gui.guildengine.invites.accept"),
                    () -> ClientPacketDistributor.sendToServer(
                            DashboardActionPayload.acceptInvitation(
                                    invitation.organizationId()
                            )
                    )
            ));

            GEButton decline = new GEButton(
                    frame,
                    501,
                    7,
                    79,
                    21,
                    Component.translatable("gui.guildengine.invites.decline"),
                    () -> ClientPacketDistributor.sendToServer(
                            DashboardActionPayload.declineInvitation(
                                    invitation.organizationId()
                            )
                    )
            );

            decline.setDanger(true);
            row.addChild(decline);

            addChild(row);
            y += 41;
        }
    }
}
