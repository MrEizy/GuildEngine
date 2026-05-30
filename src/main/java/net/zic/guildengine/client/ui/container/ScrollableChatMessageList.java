package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.PlayerHeadBadge;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationRoleText;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class ScrollableChatMessageList extends UiSurface {

    private static final int VISIBLE_MESSAGES = 4;
    private static final int ROW_HEIGHT = 32;
    private static final int ROW_GAP = 3;
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());

    private final UIFrame frame;
    private final List<OrganizationDashboardPayload.ChatMessageView> messages;
    private final boolean canManageChat;
    private final RenderableElement rowsHost;

    private int scrollOffset;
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
                0x00000000
        );

        this.frame = frame;
        this.messages = List.copyOf(messages);
        this.canManageChat = canManageChat;
        this.rowsHost = new RenderableElement(frame, 0, 0);

        addEventListener(EasyEvents.GLOBAL_MOUSE_SCROLL_EVENT, this::onMouseScrolled);

        addChild(rowsHost);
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
        int maximumOffset = maximumScrollOffset();

        if (scrollOffset < maximumOffset) {
            scrollOffset++;
            rebuildRows();
        }
    }

    public void scrollNewer() {
        if (scrollOffset > 0) {
            scrollOffset--;
            rebuildRows();
        }
    }

    public void scrollToLatest() {
        if (scrollOffset != 0) {
            scrollOffset = 0;
            rebuildRows();
        }
    }

    public boolean isShowingLatest() {
        return scrollOffset == 0;
    }

    private void onMouseScrolled(EasyEvent event) {
        if (!(event instanceof EasyMouseEvent mouseEvent)) {
            return;
        }

        if (!isPointBounded(mouseEvent.getMouseX(), mouseEvent.getMouseY())) {
            return;
        }

        if (mouseEvent.getScrollY() > 0.0D) {
            scrollOlder();
        } else if (mouseEvent.getScrollY() < 0.0D) {
            scrollNewer();
        }
    }

    private void rebuildRows() {
        rowsHost.removeChildren();
        List<OrganizationDashboardPayload.ChatMessageView> visibleMessages = visibleMessages();

        if (visibleMessages.isEmpty()) {
            rowsHost.addChild(new UiText(
                    frame,
                    6,
                    23,
                    getWidth() - 12,
                    14,
                    Component.translatable(pinnedOnly
                            ? "gui.guildengine.chat.pinned_empty"
                            : "gui.guildengine.chat.empty"),
                    GuildEngineTheme.TEXT_MUTED,
                    0.88f
            ));

            return;
        }

        int endExclusive = visibleMessages.size() - scrollOffset;
        int startIndex = Math.max(0, endExclusive - VISIBLE_MESSAGES);
        int y = 0;

        for (int index = startIndex; index < endExclusive; index++) {
            OrganizationDashboardPayload.ChatMessageView message = visibleMessages.get(index);

            UiSurface row = new UiSurface(
                    frame,
                    0,
                    y,
                    getWidth(),
                    ROW_HEIGHT,
                    message.pinned() ? GuildEngineTheme.PANEL_HOVERED : GuildEngineTheme.PANEL_RAISED,
                    message.pinned() ? GuildEngineTheme.GOLD_MUTED : GuildEngineTheme.BORDER
            );

            row.addChild(new PlayerHeadBadge(
                    frame,
                    7,
                    7,
                    18,
                    message.senderId()
            ));

            row.addChild(new UiText(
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

            row.addChild(new UiText(
                    frame,
                    rightColumnX,
                    5,
                    rightColumnWidth,
                    10,
                    roleDisplayName(message),
                    GuildEngineTheme.TEXT_MUTED,
                    0.66f
            ).rightAligned());

            row.addChild(new UiText(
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
            row.addChild(new UiText(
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
                row.addChild(new UiButton(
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
            y += ROW_HEIGHT + ROW_GAP;
        }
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

    private int maximumScrollOffset() {
        return Math.max(0, visibleMessages().size() - VISIBLE_MESSAGES);
    }
}
