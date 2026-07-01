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
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.RecruitmentMode;

public final class RecruitPanel extends DashboardPanel {

    public RecruitPanel(UIFrame frame, OrganizationDashboardPayload payload) {
        super(frame);

        if (!payload.hasOrganization()) {
            buildDiscoveryView(frame, payload);
            return;
        }

        buildRecruitmentView(frame, payload);
    }

    private void buildDiscoveryView(UIFrame frame, OrganizationDashboardPayload payload) {
        addChild(new GEText(frame, 18, 16, 300, 18,
                Component.translatable("gui.guildengine.recruit.discover_title", payload.pluralName()),
                GuildEngineTheme.GOLD, 1.4f));

        addChild(new GEText(frame, 18, 40, 470, 12,
                Component.translatable("gui.guildengine.recruit.discovery_description"),
                GuildEngineTheme.TEXT_MUTED, 0.84f));

        if (payload.openOrganizations().isEmpty()) {
            addChild(new GEText(frame, 18, 82, 470, 14,
                    Component.translatable("gui.guildengine.recruit.no_open", payload.pluralName()),
                    GuildEngineTheme.TEXT_MUTED, 0.9f));
            addChild(new GEText(frame, 18, 104, 470, 12,
                    Component.translatable("gui.guildengine.recruit.invites_hint"),
                    GuildEngineTheme.TEXT_MUTED, 0.8f));
            return;
        }

        GEScrollList list = new GEScrollList(
                frame,
                18,
                64,
                598,
                179,
                GuildEngineTheme.PANEL,
                GuildEngineTheme.BORDER,
                4,
                8,
                37,
                GEScrollList.Anchor.START
        ) {
            @Override
            protected int entryCount() {
                return payload.openOrganizations().size();
            }

            @Override
            protected Component emptyMessage() {
                return Component.translatable("gui.guildengine.recruit.no_open", payload.pluralName());
            }

            @Override
            protected void addRow(int index, int y) {
                OrganizationDashboardPayload.OpenOrganizationView organization = payload.openOrganizations().get(index);
                GEPanel row = new GEPanel(frame, 7, y, getWidth() - 14, 31,
                        GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);

                row.addChild(new GEText(frame, 11, 10, 280, 12,
                        organization.organizationName(), GuildEngineTheme.TEXT_PRIMARY, 0.92f));
                row.addChild(new GEText(frame, 331, 10, 104, 12,
                        Component.translatable("gui.guildengine.value.fraction", organization.memberCount(), organization.maximumMembers()),
                        GuildEngineTheme.JADE, 0.84f).rightAligned());
                row.addChild(new GEButton(frame, 501, 5, 72, 21,
                        Component.translatable("gui.guildengine.recruit.join"),
                        () -> ClientPacketDistributor.sendToServer(
                                DashboardActionPayload.joinOpenOrganization(organization.organizationId())
                        )));
                rowsHost.addChild(row);
            }
        };
        list.addRangeText(8, 160, 160, 10, 0.66f);
        list.addScrollButtons(511, 154, 28, 18, 547, 154);
        list.rebuildRows();
        addChild(list);
    }

    private void buildRecruitmentView(UIFrame frame, OrganizationDashboardPayload payload) {
        addChild(new GEText(frame, 18, 16, 280, 18,
                Component.translatable("gui.guildengine.recruit.title"),
                GuildEngineTheme.GOLD, 1.4f));

        if (!payload.viewerHasPermission(OrganizationPermission.INVITE_MEMBERS)) {
            addChild(new GEText(frame, 18, 48, 430, 14,
                    Component.translatable("gui.guildengine.recruit.no_permission"),
                    GuildEngineTheme.TEXT_MUTED, 0.9f));
            return;
        }

        boolean recruitmentClosed = RecruitmentMode.CLOSED.id().equals(payload.recruitmentModeId());
        addRecruitablePlayersList(frame, payload, recruitmentClosed);
        addPendingInvitationsList(frame, payload);
    }

    private void addRecruitablePlayersList(UIFrame frame, OrganizationDashboardPayload payload, boolean recruitmentClosed) {
        GEScrollList list = new GEScrollList(
                frame,
                18,
                43,
                286,
                200,
                GuildEngineTheme.PANEL,
                GuildEngineTheme.BORDER,
                4,
                28,
                34,
                GEScrollList.Anchor.START
        ) {
            @Override
            protected int entryCount() {
                return recruitmentClosed ? 0 : payload.recruitablePlayers().size();
            }

            @Override
            protected Component emptyMessage() {
                return Component.translatable(recruitmentClosed
                        ? "gui.guildengine.recruit.closed"
                        : "gui.guildengine.recruit.no_players");
            }

            @Override
            protected void addRow(int index, int y) {
                OrganizationDashboardPayload.RecruitablePlayerView player = payload.recruitablePlayers().get(index);
                GEPanel row = new GEPanel(frame, 7, y, getWidth() - 14, 29,
                        GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);

                row.addChild(new GEText(frame, 10, 9, 168, 12,
                        player.playerName(), GuildEngineTheme.TEXT_PRIMARY, 0.9f));
                row.addChild(new GEButton(frame, 197, 4, 66, 21,
                        Component.translatable("gui.guildengine.recruit.invite"),
                        () -> ClientPacketDistributor.sendToServer(DashboardActionPayload.invitePlayer(player.playerId()))));
                rowsHost.addChild(row);
            }
        };
        list.addTitle(10, 9, 210, Component.translatable("gui.guildengine.recruit.online_players"));
        list.addRangeText(9, 181, 130, 10, 0.64f);
        list.addScrollButtons(199, 175, 28, 18, 234, 175);
        list.rebuildRows();
        addChild(list);
    }

    private void addPendingInvitationsList(UIFrame frame, OrganizationDashboardPayload payload) {
        GEScrollList list = new GEScrollList(
                frame,
                330,
                43,
                286,
                200,
                GuildEngineTheme.PANEL,
                GuildEngineTheme.BORDER,
                4,
                28,
                34,
                GEScrollList.Anchor.START
        ) {
            @Override
            protected int entryCount() {
                return payload.outgoingInvitations().size();
            }

            @Override
            protected Component emptyMessage() {
                return Component.translatable("gui.guildengine.recruit.no_pending");
            }

            @Override
            protected void addRow(int index, int y) {
                OrganizationDashboardPayload.OutgoingInvitationView invitation = payload.outgoingInvitations().get(index);
                GEPanel row = new GEPanel(frame, 7, y, getWidth() - 14, 29,
                        GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);

                row.addChild(new GEText(frame, 10, 9, 168, 12,
                        invitation.playerName().isBlank()
                                ? Component.translatable("gui.guildengine.player.unknown")
                                : Component.literal(invitation.playerName()),
                        GuildEngineTheme.TEXT_PRIMARY, 0.9f));

                GEButton cancel = new GEButton(frame, 197, 4, 66, 21,
                        Component.translatable("gui.guildengine.cancel"),
                        () -> ClientPacketDistributor.sendToServer(
                                DashboardActionPayload.cancelInvitation(invitation.playerId())
                        ));
                cancel.setDanger(true);
                row.addChild(cancel);
                rowsHost.addChild(row);
            }
        };
        list.addTitle(10, 9, 210, Component.translatable("gui.guildengine.recruit.pending"));
        list.addRangeText(9, 181, 130, 10, 0.64f);
        list.addScrollButtons(199, 175, 28, 18, 234, 175);
        list.rebuildRows();
        addChild(list);
    }
}
