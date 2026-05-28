package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.Organization;

import java.util.List;


public final class ScrollableChatMessageList extends UiSurface {

    private static final int VISIBLE_MESSAGES = 4;
    private static final int ROW_HEIGHT = 32;
    private static final int ROW_GAP = 3;

    private final UIFrame frame;
    private final List<OrganizationDashboardPayload.ChatMessageView> messages;
    private final RenderableElement rowsHost;
    private final UiText rangeText;

    private int scrollOffset;

    public ScrollableChatMessageList(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            List<OrganizationDashboardPayload.ChatMessageView> messages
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
        this.rowsHost = new RenderableElement(frame, 0, 0);
        this.rangeText = new UiText(
                frame,
                width - 170,
                height - 10,
                164,
                9,
                "",
                GuildEngineTheme.TEXT_MUTED,
                0.68f
        ).rightAligned();

        addEventListener(EasyEvents.GLOBAL_MOUSE_SCROLL_EVENT, this::onMouseScrolled);

        addChild(rowsHost);
        addChild(rangeText);
        rebuildRows();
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

        if (messages.isEmpty()) {
            rowsHost.addChild(new UiText(
                    frame,
                    6,
                    23,
                    getWidth() - 12,
                    14,
                    Component.translatable("gui.guildengine.chat.empty"),
                    GuildEngineTheme.TEXT_MUTED,
                    0.88f
            ));

            rangeText.setText(Component.literal(""));
            return;
        }

        int endExclusive = messages.size() - scrollOffset;
        int startIndex = Math.max(0, endExclusive - VISIBLE_MESSAGES);
        int y = 0;

        for (int index = startIndex; index < endExclusive; index++) {
            OrganizationDashboardPayload.ChatMessageView message = messages.get(index);

            UiSurface row = new UiSurface(
                    frame,
                    0,
                    y,
                    getWidth(),
                    ROW_HEIGHT,
                    GuildEngineTheme.PANEL_RAISED,
                    GuildEngineTheme.BORDER
            );

            row.addChild(new UiText(
                    frame,
                    9,
                    6,
                    180,
                    10,
                    message.senderName(),
                    GuildEngineTheme.GOLD_MUTED,
                    0.78f
            ));

            row.addChild(new UiText(
                    frame,
                    150,
                    6,
                    140,
                    10,
                    roleDisplayName(message),
                    GuildEngineTheme.TEXT_MUTED,
                    0.70f
            ));

            row.addChild(new UiText(
                    frame,
                    9,
                    18,
                    getWidth() - 18,
                    11,
                    message.message(),
                    GuildEngineTheme.TEXT_PRIMARY,
                    0.76f
            ));

            rowsHost.addChild(row);
            y += ROW_HEIGHT + ROW_GAP;
        }

        rangeText.setText(Component.translatable("gui.guildengine.chat.range", startIndex + 1, endExclusive, messages.size()));
    }

    private static Component roleDisplayName(OrganizationDashboardPayload.ChatMessageView message) {
        return switch (message.roleId()) {
            case Organization.OFFICER_ROLE_ID -> Component.translatable("gui.guildengine.role.officer");
            case Organization.MEMBER_ROLE_ID -> Component.translatable("gui.guildengine.role.member");
            default -> message.roleName().isBlank()
                    ? Component.translatable("gui.guildengine.role.member")
                    : Component.literal(message.roleName());
        };
    }

    private int maximumScrollOffset() {
        return Math.max(0, messages.size() - VISIBLE_MESSAGES);
    }
}
