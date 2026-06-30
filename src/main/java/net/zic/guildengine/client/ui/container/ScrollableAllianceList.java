package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.AllianceSection;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.core.GuildLayout;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.client.ui.widgets.GEButton;
import net.zic.guildengine.client.ui.widgets.GECard;
import net.zic.guildengine.client.ui.widgets.GEScrollList;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class ScrollableAllianceList extends GEScrollList {

    private static final int VISIBLE_ROWS = 4;

    private final AllianceSection section;
    private final OrganizationDashboardPayload payload;
    private final boolean canManage;

    public ScrollableAllianceList(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            AllianceSection section,
            OrganizationDashboardPayload payload,
            boolean canManage
    ) {
        super(
                frame,
                x,
                y,
                width,
                height,
                GuildEngineTheme.PANEL_RAISED,
                GuildEngineTheme.BORDER,
                VISIBLE_ROWS,
                29,
                29,
                Anchor.START
        );

        this.section = section;
        this.payload = payload;
        this.canManage = canManage;

        addTitle(10, 9, width - 110, Component.translatable(sectionTitleKey(section)));
        addRangeText(width - 191, height - 22, 86, 10, 0.67f);
        addScrollButtons(width - 64, height - 27, 26, 18, width - 34, height - 27);
        setEmptyTextY(45);
        rebuildRows();
    }

    @Override
    protected int entryCount() {
        return switch (section) {
            case ALLIES -> payload.alliances().size();
            case INCOMING -> payload.incomingAllianceRequests().size();
            case OUTGOING -> payload.outgoingAllianceRequests().size();
            case DISCOVER -> payload.allianceCandidates().size();
        };
    }

    @Override
    protected Component emptyMessage() {
        return Component.translatable(emptyMessageKey());
    }

    @Override
    protected void addRow(int index, int y) {
        GECard row = new GECard(frame, 9, y, getWidth() - 18, 25);

        switch (section) {
            case ALLIES -> addAllianceRow(row, payload.alliances().get(index));
            case INCOMING -> addIncomingRow(row, payload.incomingAllianceRequests().get(index));
            case OUTGOING -> addOutgoingRow(row, payload.outgoingAllianceRequests().get(index));
            case DISCOVER -> addCandidateRow(row, payload.allianceCandidates().get(index));
        }

        rowsHost.addChild(row);
    }

    private void addAllianceRow(
            GECard row,
            OrganizationDashboardPayload.AllianceView alliance
    ) {
        addNameAndCount(row, alliance.organizationName(), alliance.memberCount());

        if (canManage) {
            row.addChild(new GEButton(
                    frame,
                    getWidth() - 105,
                    3,
                    76,
                    19,
                    Component.translatable("gui.guildengine.alliances.end"),
                    () -> ClientPacketDistributor.sendToServer(
                            DashboardActionPayload.endAlliance(alliance.allianceId())
                    )
            ).danger());
        }
    }

    private void addIncomingRow(
            GECard row,
            OrganizationDashboardPayload.AllianceRequestView request
    ) {
        addNameAndCount(row, request.organizationName(), request.memberCount());

        row.addChild(new GEButton(
                frame,
                getWidth() - 184,
                3,
                70,
                19,
                Component.translatable("gui.guildengine.invites.accept"),
                () -> ClientPacketDistributor.sendToServer(
                        DashboardActionPayload.acceptAllianceRequest(request.requestId())
                )
        ));

        row.addChild(new GEButton(
                frame,
                getWidth() - 107,
                3,
                78,
                19,
                Component.translatable("gui.guildengine.invites.decline"),
                () -> ClientPacketDistributor.sendToServer(
                        DashboardActionPayload.declineAllianceRequest(request.requestId())
                )
        ).danger());
    }

    private void addOutgoingRow(
            GECard row,
            OrganizationDashboardPayload.AllianceRequestView request
    ) {
        addNameAndCount(row, request.organizationName(), request.memberCount());

        row.addChild(new GEButton(
                frame,
                getWidth() - 105,
                3,
                76,
                19,
                Component.translatable("gui.guildengine.cancel"),
                () -> ClientPacketDistributor.sendToServer(
                        DashboardActionPayload.cancelAllianceRequest(request.requestId())
                )
        ).danger());
    }

    private void addCandidateRow(
            GECard row,
            OrganizationDashboardPayload.AllianceCandidateView candidate
    ) {
        addNameAndCount(row, candidate.organizationName(), candidate.memberCount());

        row.addChild(new GEButton(
                frame,
                getWidth() - 105,
                3,
                76,
                19,
                Component.translatable("gui.guildengine.alliances.propose"),
                () -> ClientPacketDistributor.sendToServer(
                        DashboardActionPayload.proposeAlliance(candidate.organizationId())
                )
        ));
    }

    private void addNameAndCount(GECard row, String name, int memberCount) {
        row.addChild(new UiText(
                frame,
                10,
                8,
                254,
                11,
                GuildLayout.shorten(name, 34),
                GuildEngineTheme.TEXT_PRIMARY,
                0.84f
        ));

        row.addChild(new UiText(
                frame,
                270,
                8,
                92,
                11,
                Component.translatable("gui.guildengine.alliances.members", memberCount),
                GuildEngineTheme.TEXT_MUTED,
                0.73f
        ));
    }

    private String emptyMessageKey() {
        return switch (section) {
            case ALLIES -> "gui.guildengine.alliances.empty.allies";
            case INCOMING -> canManage
                    ? "gui.guildengine.alliances.empty.incoming"
                    : "gui.guildengine.alliances.no_respond_permission";
            case OUTGOING -> canManage
                    ? "gui.guildengine.alliances.empty.outgoing"
                    : "gui.guildengine.alliances.no_propose_permission";
            case DISCOVER -> canManage
                    ? "gui.guildengine.alliances.empty.discover"
                    : "gui.guildengine.alliances.no_propose_permission";
        };
    }

    private static String sectionTitleKey(AllianceSection section) {
        return switch (section) {
            case ALLIES -> "gui.guildengine.alliances.section.allies";
            case INCOMING -> "gui.guildengine.alliances.section.incoming";
            case OUTGOING -> "gui.guildengine.alliances.section.outgoing";
            case DISCOVER -> "gui.guildengine.alliances.section.discover";
        };
    }
}
