package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.AllianceSection;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;


public final class ScrollableAllianceList extends UiSurface {

    private static final int VISIBLE_ROWS = 4;

    private final UIFrame frame;
    private final AllianceSection section;
    private final OrganizationDashboardPayload payload;
    private final boolean canManage;
    private final RenderableElement rowsHost;
    private final UiText rangeText;

    private int scrollOffset;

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
        super(frame, x, y, width, height, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);

        this.frame = frame;
        this.section = section;
        this.payload = payload;
        this.canManage = canManage;
        this.rowsHost = new RenderableElement(frame, 0, 0);

        addChild(new UiText(
                frame,
                10,
                9,
                width - 110,
                11,
                Component.translatable(sectionTitleKey(section)),
                GuildEngineTheme.TEXT_MUTED,
                0.74f
        ));

        rangeText = new UiText(
                frame,
                width - 191,
                height - 22,
                86,
                10,
                "",
                GuildEngineTheme.TEXT_MUTED,
                0.67f
        );

        addChild(rowsHost);
        addChild(rangeText);
        addChild(new UiButton(frame, width - 64, height - 27, 26, 18, Component.translatable("gui.guildengine.control.up"), this::scrollUp));
        addChild(new UiButton(frame, width - 34, height - 27, 26, 18, Component.translatable("gui.guildengine.control.down"), this::scrollDown));

        addEventListener(EasyEvents.GLOBAL_MOUSE_SCROLL_EVENT, this::onMouseScrolled);
        rebuildRows();
    }

    private void onMouseScrolled(EasyEvent event) {
        if (!(event instanceof EasyMouseEvent mouseEvent)
                || !isPointBounded(mouseEvent.getMouseX(), mouseEvent.getMouseY())) {
            return;
        }

        if (mouseEvent.getScrollY() > 0.0D) {
            scrollUp();
        } else if (mouseEvent.getScrollY() < 0.0D) {
            scrollDown();
        }
    }

    private void scrollUp() {
        if (scrollOffset > 0) {
            scrollOffset--;
            rebuildRows();
        }
    }

    private void scrollDown() {
        if (scrollOffset < maximumScrollOffset()) {
            scrollOffset++;
            rebuildRows();
        }
    }

    private void rebuildRows() {
        rowsHost.removeChildren();

        int size = entryCount();
        int end = Math.min(size, scrollOffset + VISIBLE_ROWS);
        int y = 29;

        for (int index = scrollOffset; index < end; index++) {
            addRow(index, y);
            y += 29;
        }

        if (size == 0) {
            rowsHost.addChild(new UiText(
                    frame,
                    12,
                    45,
                    getWidth() - 24,
                    12,
                    Component.translatable(emptyMessageKey()),
                    GuildEngineTheme.TEXT_MUTED,
                    0.83f
            ));
            rangeText.setText(Component.literal(""));
        } else {
            rangeText.setText(Component.translatable("gui.guildengine.pagination", scrollOffset + 1, end, size));
        }
    }

    private void addRow(int index, int y) {
        UiSurface row = new UiSurface(
                frame,
                9,
                y,
                getWidth() - 18,
                25,
                GuildEngineTheme.PANEL,
                GuildEngineTheme.BORDER
        );

        switch (section) {
            case ALLIES -> addAllianceRow(row, payload.alliances().get(index));
            case INCOMING -> addIncomingRow(row, payload.incomingAllianceRequests().get(index));
            case OUTGOING -> addOutgoingRow(row, payload.outgoingAllianceRequests().get(index));
            case DISCOVER -> addCandidateRow(row, payload.allianceCandidates().get(index));
        }

        rowsHost.addChild(row);
    }

    private void addAllianceRow(
            UiSurface row,
            OrganizationDashboardPayload.AllianceView alliance
    ) {
        addNameAndCount(row, alliance.organizationName(), alliance.memberCount());

        if (canManage) {
            UiButton end = new UiButton(
                    frame,
                    getWidth() - 105,
                    3,
                    76,
                    19,
                    Component.translatable("gui.guildengine.alliances.end"),
                    () -> ClientPacketDistributor.sendToServer(
                            DashboardActionPayload.endAlliance(alliance.allianceId())
                    )
            );

            end.setDanger(true);
            row.addChild(end);
        }
    }

    private void addIncomingRow(
            UiSurface row,
            OrganizationDashboardPayload.AllianceRequestView request
    ) {
        addNameAndCount(row, request.organizationName(), request.memberCount());

        row.addChild(new UiButton(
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

        UiButton decline = new UiButton(
                frame,
                getWidth() - 107,
                3,
                78,
                19,
                Component.translatable("gui.guildengine.invites.decline"),
                () -> ClientPacketDistributor.sendToServer(
                        DashboardActionPayload.declineAllianceRequest(request.requestId())
                )
        );
        decline.setDanger(true);
        row.addChild(decline);
    }

    private void addOutgoingRow(
            UiSurface row,
            OrganizationDashboardPayload.AllianceRequestView request
    ) {
        addNameAndCount(row, request.organizationName(), request.memberCount());

        UiButton cancel = new UiButton(
                frame,
                getWidth() - 105,
                3,
                76,
                19,
                Component.translatable("gui.guildengine.cancel"),
                () -> ClientPacketDistributor.sendToServer(
                        DashboardActionPayload.cancelAllianceRequest(request.requestId())
                )
        );
        cancel.setDanger(true);
        row.addChild(cancel);
    }

    private void addCandidateRow(
            UiSurface row,
            OrganizationDashboardPayload.AllianceCandidateView candidate
    ) {
        addNameAndCount(row, candidate.organizationName(), candidate.memberCount());

        row.addChild(new UiButton(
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

    private void addNameAndCount(UiSurface row, String name, int memberCount) {
        row.addChild(new UiText(
                frame,
                10,
                8,
                254,
                11,
                shorten(name, 34),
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

    private int entryCount() {
        return switch (section) {
            case ALLIES -> payload.alliances().size();
            case INCOMING -> payload.incomingAllianceRequests().size();
            case OUTGOING -> payload.outgoingAllianceRequests().size();
            case DISCOVER -> payload.allianceCandidates().size();
        };
    }

    private int maximumScrollOffset() {
        return Math.max(0, entryCount() - VISIBLE_ROWS);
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

    private static String shorten(String text, int maximumLength) {
        return text.length() <= maximumLength
                ? text
                : text.substring(0, maximumLength - 2) + "..";
    }
}
