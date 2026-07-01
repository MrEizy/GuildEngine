package net.zic.guildengine.client.ui.dashboard;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.widgets.GEButton;
import net.zic.guildengine.client.ui.widgets.GEPanel;
import net.zic.guildengine.client.ui.widgets.GEScrollList;
import net.zic.guildengine.client.ui.widgets.GEText;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class InvitationsPanel extends DashboardPanel {

    public InvitationsPanel(UIFrame frame, OrganizationDashboardPayload payload) {
        super(frame);

        addChild(new GEText(frame, 18, 16, 280, 18,
                Component.translatable("gui.guildengine.invites.title"),
                GuildEngineTheme.GOLD, 1.4f));
        addChild(new GEText(frame, 18, 39, 410, 12,
                Component.translatable("gui.guildengine.invites.description"),
                GuildEngineTheme.TEXT_MUTED, 0.84f));

        GEScrollList list = new GEScrollList(
                frame,
                18,
                64,
                598,
                179,
                GuildEngineTheme.PANEL,
                GuildEngineTheme.BORDER,
                3,
                8,
                41,
                GEScrollList.Anchor.START
        ) {
            @Override
            protected int entryCount() {
                return payload.receivedInvitations().size();
            }

            @Override
            protected Component emptyMessage() {
                return Component.translatable("gui.guildengine.invites.empty");
            }

            @Override
            protected void addRow(int index, int y) {
                OrganizationDashboardPayload.ReceivedInvitationView invitation = payload.receivedInvitations().get(index);
                GEPanel row = new GEPanel(frame, 7, y, getWidth() - 14, 34,
                        GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);

                row.addChild(new GEText(frame, 12, 12, 300, 12,
                        invitation.organizationName(), GuildEngineTheme.TEXT_PRIMARY, 0.94f));
                row.addChild(new GEButton(frame, 413, 7, 78, 21,
                        Component.translatable("gui.guildengine.invites.accept"),
                        () -> ClientPacketDistributor.sendToServer(
                                DashboardActionPayload.acceptInvitation(invitation.organizationId())
                        )));

                GEButton decline = new GEButton(frame, 501, 7, 72, 21,
                        Component.translatable("gui.guildengine.invites.decline"),
                        () -> ClientPacketDistributor.sendToServer(
                                DashboardActionPayload.declineInvitation(invitation.organizationId())
                        ));
                decline.setDanger(true);
                row.addChild(decline);
                rowsHost.addChild(row);
            }
        };
        list.addRangeText(8, 160, 150, 10, 0.66f);
        list.addScrollButtons(511, 154, 28, 18, 547, 154);
        list.rebuildRows();
        addChild(list);
    }
}
