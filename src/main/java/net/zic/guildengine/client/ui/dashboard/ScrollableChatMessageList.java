package net.zic.guildengine.client.ui.dashboard;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.widgets.PlayerHeadBadge;
import net.zic.guildengine.client.ui.widgets.GEText;
import net.zic.guildengine.client.ui.widgets.GEButton;
import net.zic.guildengine.client.ui.widgets.GECard;
import net.zic.guildengine.client.ui.widgets.GEScrollList;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationRoleText;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class ScrollableChatMessageList extends GEScrollList {

    private static final int VISIBLE_MESSAGES = 4;
    private static final int ROW_HEIGHT = 32;
    private static final int ROW_GAP = 3;
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());

    private final List<OrganizationDashboardPayload.ChatMessageView> messages;
    private final boolean canManageChat;

    private boolean pinnedOnly;

    public ScrollableChatMessageList(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            List<OrganizationDashboardPayload.ChatMessageView> messages,
            boolean canManageChat
    ) {
        super(
                frame,
                x,
                y,
                width,
                height,
                GuildEngineTheme.PANEL,
                0x00000000,
                VISIBLE_MESSAGES,
                0,
                ROW_HEIGHT + ROW_GAP,
                Anchor.END
        );

        this.messages = List.copyOf(messages);
        this.canManageChat = canManageChat;
        setEmptyTextY(23);
        rebuildRows();
    }

    public void showAllMessages() {
        if (pinnedOnly) {
            pinnedOnly = false;
            scrollOffset = 0;
            rebuildRows();
        }
    }

    public void showPinnedMessages() {
        if (!pinnedOnly) {
            pinnedOnly = true;
            scrollOffset = 0;
            rebuildRows();
        }
    }

    public void scrollOlder() {
        scrollUp();
    }

    public void scrollNewer() {
        scrollDown();
    }

    public boolean isShowingLatest() {
        return isAtLatest();
    }

    @Override
    protected int entryCount() {
        return visibleMessages().size();
    }

    @Override
    protected Component emptyMessage() {
        return Component.translatable(pinnedOnly
                ? "gui.guildengine.chat.pinned_empty"
                : "gui.guildengine.chat.empty");
    }

    @Override
    protected void addRow(int index, int y) {
        OrganizationDashboardPayload.ChatMessageView message = visibleMessages().get(index);

        GECard row = new GECard(
                frame,
                0,
                y,
                getWidth(),
                ROW_HEIGHT,
                message.pinned()
        );

        row.addChild(new PlayerHeadBadge(
                frame,
                7,
                7,
                18,
                message.senderId()
        ));

        row.addChild(new GEText(
                frame,
                31,
                5,
                170,
                10,
                message.senderName(),
                GuildEngineTheme.GOLD_MUTED,
                0.76f
        ));

        int pinButtonWidth = canManageChat ? 22 : 0;
        int rightColumnWidth = 144;
        int rightColumnX = getWidth() - rightColumnWidth - pinButtonWidth - 22;

        row.addChild(new GEText(
                frame,
                rightColumnX,
                5,
                rightColumnWidth,
                10,
                roleDisplayName(message),
                GuildEngineTheme.TEXT_MUTED,
                0.66f
        ).rightAligned());

        row.addChild(new GEText(
                frame,
                rightColumnX,
                19,
                rightColumnWidth,
                10,
                timeText(message),
                GuildEngineTheme.TEXT_MUTED,
                0.56f
        ).rightAligned());

        int messageWidth = Math.max(80, rightColumnX - 39);
        row.addChild(new GEText(
                frame,
                31,
                18,
                messageWidth,
                11,
                message.message(),
                GuildEngineTheme.TEXT_PRIMARY,
                0.74f
        ));

        if (canManageChat) {
            row.addChild(new GEButton(
                    frame,
                    getWidth() - 30,
                    8,
                    24,
                    18,
                    Component.literal(message.pinned() ? "⌖" : "⌙"),
                    () -> ClientPacketDistributor.sendToServer(
                            DashboardActionPayload.setChatMessagePinned(message.id(), !message.pinned())
                    )
            ));
        }

        rowsHost.addChild(row);
    }

    private List<OrganizationDashboardPayload.ChatMessageView> visibleMessages() {
        if (!pinnedOnly) {
            return messages;
        }

        return messages.stream()
                .filter(OrganizationDashboardPayload.ChatMessageView::pinned)
                .toList();
    }

    private static Component roleDisplayName(OrganizationDashboardPayload.ChatMessageView message) {
        String fallbackTranslationKey = Organization.OWNER_ROLE_ID.equals(message.roleId())
                ? "gui.guildengine.role.owner"
                : "gui.guildengine.role.member";

        return OrganizationRoleText.component(message.roleName(), fallbackTranslationKey);
    }

    private static Component timeText(OrganizationDashboardPayload.ChatMessageView message) {
        return Component.literal(TIME_FORMAT.format(Instant.ofEpochMilli(message.sentAtMillis())));
    }
}
