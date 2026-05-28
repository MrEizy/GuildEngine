package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.RecruitmentMode;

public final class RecruitPanel extends UiSurface {

    public RecruitPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload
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

        if (!payload.hasOrganization()) {
            buildDiscoveryView(frame, payload);
            return;
        }

        buildRecruitmentView(frame, payload);
    }

    private void buildDiscoveryView(
            UIFrame frame,
            OrganizationDashboardPayload payload
    ) {
        addChild(new UiText(
                frame,
                18,
                16,
                300,
                18,
                Component.translatable("gui.guildengine.recruit.discover_title", payload.pluralName()),
                GuildEngineTheme.GOLD,
                1.4f
        ));

        addChild(new UiText(
                frame,
                18,
                40,
                470,
                12,
                Component.translatable("gui.guildengine.recruit.discovery_description"),
                GuildEngineTheme.TEXT_MUTED,
                0.84f
        ));

        if (payload.openOrganizations().isEmpty()) {
            addChild(new UiText(
                    frame,
                    18,
                    82,
                    470,
                    14,
                    Component.translatable("gui.guildengine.recruit.no_open", payload.pluralName()),
                    GuildEngineTheme.TEXT_MUTED,
                    0.9f
            ));

            addChild(new UiText(
                    frame,
                    18,
                    104,
                    470,
                    12,
                    Component.translatable("gui.guildengine.recruit.invites_hint"),
                    GuildEngineTheme.TEXT_MUTED,
                    0.8f
            ));
            return;
        }

        int y = 65;
        int shown = Math.min(payload.openOrganizations().size(), 5);

        for (int index = 0; index < shown; index++) {
            OrganizationDashboardPayload.OpenOrganizationView organization =
                    payload.openOrganizations().get(index);

            UiSurface row = new UiSurface(
                    frame,
                    18,
                    y,
                    598,
                    31,
                    GuildEngineTheme.PANEL_RAISED,
                    GuildEngineTheme.BORDER
            );

            row.addChild(new UiText(
                    frame,
                    11,
                    10,
                    280,
                    12,
                    organization.organizationName(),
                    GuildEngineTheme.TEXT_PRIMARY,
                    0.92f
            ));

            row.addChild(new UiText(
                    frame,
                    331,
                    10,
                    104,
                    12,
                    Component.translatable("gui.guildengine.value.fraction", organization.memberCount(), organization.maximumMembers()),
                    GuildEngineTheme.JADE,
                    0.84f
            ).rightAligned());

            row.addChild(new UiButton(
                    frame,
                    501,
                    5,
                    83,
                    21,
                    Component.translatable("gui.guildengine.recruit.join"),
                    () -> ClientPacketDistributor.sendToServer(
                            DashboardActionPayload.joinOpenOrganization(
                                    organization.organizationId()
                            )
                    )
            ));

            addChild(row);
            y += 37;
        }
    }

    private void buildRecruitmentView(
            UIFrame frame,
            OrganizationDashboardPayload payload
    ) {
        addChild(new UiText(
                frame,
                18,
                16,
                280,
                18,
                Component.translatable("gui.guildengine.recruit.title"),
                GuildEngineTheme.GOLD,
                1.4f
        ));

        if (!payload.viewerHasPermission(OrganizationPermission.INVITE_MEMBERS)) {
            addChild(new UiText(
                    frame,
                    18,
                    48,
                    430,
                    14,
                    Component.translatable("gui.guildengine.recruit.no_permission"),
                    GuildEngineTheme.TEXT_MUTED,
                    0.9f
            ));
            return;
        }

        addChild(new UiText(
                frame,
                18,
                43,
                240,
                12,
                Component.translatable("gui.guildengine.recruit.online_players"),
                GuildEngineTheme.TEXT_MUTED,
                0.78f
        ));

        int recruitY = 61;
        boolean recruitmentClosed = RecruitmentMode.CLOSED.id().equals(
                payload.recruitmentModeId()
        );

        if (recruitmentClosed) {
            addChild(new UiText(
                    frame,
                    18,
                    recruitY + 8,
                    270,
                    12,
                    Component.translatable("gui.guildengine.recruit.closed"),
                    GuildEngineTheme.TEXT_MUTED,
                    0.84f
            ));
        } else {
            int shownPlayers = Math.min(payload.recruitablePlayers().size(), 3);

            if (shownPlayers == 0) {
                addChild(new UiText(
                        frame,
                        18,
                        recruitY + 8,
                        250,
                        12,
                        Component.translatable("gui.guildengine.recruit.no_players"),
                        GuildEngineTheme.TEXT_MUTED,
                        0.84f
                ));
            }

            for (int index = 0; index < shownPlayers; index++) {
                OrganizationDashboardPayload.RecruitablePlayerView player =
                        payload.recruitablePlayers().get(index);

                UiSurface row = new UiSurface(
                        frame,
                        18,
                        recruitY,
                        286,
                        29,
                        GuildEngineTheme.PANEL_RAISED,
                        GuildEngineTheme.BORDER
                );

                row.addChild(new UiText(
                        frame,
                        10,
                        9,
                        170,
                        12,
                        player.playerName(),
                        GuildEngineTheme.TEXT_PRIMARY,
                        0.9f
                ));

                row.addChild(new UiButton(
                        frame,
                        202,
                        4,
                        74,
                        21,
                        Component.translatable("gui.guildengine.recruit.invite"),
                        () -> ClientPacketDistributor.sendToServer(
                                DashboardActionPayload.invitePlayer(player.playerId())
                        )
                ));

                addChild(row);
                recruitY += 34;
            }
        }

        addChild(new UiText(
                frame,
                330,
                43,
                240,
                12,
                Component.translatable("gui.guildengine.recruit.pending"),
                GuildEngineTheme.TEXT_MUTED,
                0.78f
        ));

        int pendingY = 61;
        int shownPending = Math.min(payload.outgoingInvitations().size(), 4);

        if (shownPending == 0) {
            addChild(new UiText(
                    frame,
                    330,
                    pendingY + 8,
                    240,
                    12,
                    Component.translatable("gui.guildengine.recruit.no_pending"),
                    GuildEngineTheme.TEXT_MUTED,
                    0.84f
            ));
        }

        for (int index = 0; index < shownPending; index++) {
            OrganizationDashboardPayload.OutgoingInvitationView invitation =
                    payload.outgoingInvitations().get(index);

            UiSurface row = new UiSurface(
                    frame,
                    330,
                    pendingY,
                    286,
                    29,
                    GuildEngineTheme.PANEL_RAISED,
                    GuildEngineTheme.BORDER
            );

            row.addChild(new UiText(
                    frame,
                    10,
                    9,
                    170,
                    12,
                    invitation.playerName().isBlank()
                            ? Component.translatable("gui.guildengine.player.unknown")
                            : Component.literal(invitation.playerName()),
                    GuildEngineTheme.TEXT_PRIMARY,
                    0.9f
            ));

            UiButton cancel = new UiButton(
                    frame,
                    202,
                    4,
                    74,
                    21,
                    Component.translatable("gui.guildengine.cancel"),
                    () -> ClientPacketDistributor.sendToServer(
                            DashboardActionPayload.cancelInvitation(
                                    invitation.playerId()
                            )
                    )
            );

            cancel.setDanger(true);
            row.addChild(cancel);

            addChild(row);
            pendingY += 34;
        }
    }
}
