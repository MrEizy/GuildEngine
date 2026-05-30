package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.zic.guildengine.activity.OrganizationActivityCategory;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.OrganizationRoleText;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class ScrollableActivityLogList extends UiSurface {

    private static final String CATEGORY_ALL = "all";
    private static final int VISIBLE_ENTRIES = 5;
    private static final int ROW_HEIGHT = 26;
    private static final int ROW_GAP = 4;
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final UIFrame frame;
    private final List<OrganizationDashboardPayload.ActivityLogView> entries;
    private final RenderableElement rowsHost;

    private int scrollOffset;
    private String categoryId = CATEGORY_ALL;

    public ScrollableActivityLogList(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            List<OrganizationDashboardPayload.ActivityLogView> entries
    ) {
        super(frame, x, y, width, height, GuildEngineTheme.PANEL, 0x00000000);
        this.frame = frame;
        this.entries = List.copyOf(entries);
        this.rowsHost = new RenderableElement(frame, 0, 0);

        addEventListener(EasyEvents.GLOBAL_MOUSE_SCROLL_EVENT, this::onMouseScrolled);
        addChild(rowsHost);
        rebuildRows();
    }

    public void showCategory(String categoryId) {
        String next = categoryId == null || categoryId.isBlank() ? CATEGORY_ALL : categoryId;
        if (this.categoryId.equals(next)) {
            return;
        }

        this.categoryId = next;
        scrollOffset = 0;
        rebuildRows();
    }

    public void scrollOlder() {
        int maximumOffset = maximumScrollOffset();
        if (scrollOffset < maximumOffset) {
            scrollOffset++;
            rebuildRows();
        }
    }

    public void scrollToLatest() {
        if (scrollOffset != 0) {
            scrollOffset = 0;
            rebuildRows();
        }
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
        } else if (mouseEvent.getScrollY() < 0.0D && scrollOffset > 0) {
            scrollOffset--;
            rebuildRows();
        }
    }

    private void rebuildRows() {
        rowsHost.removeChildren();
        List<OrganizationDashboardPayload.ActivityLogView> visible = visibleEntries();

        if (visible.isEmpty()) {
            rowsHost.addChild(new UiText(
                    frame,
                    6,
                    32,
                    getWidth() - 12,
                    14,
                    Component.translatable("gui.guildengine.activity.empty"),
                    GuildEngineTheme.TEXT_MUTED,
                    0.88f
            ));
            return;
        }

        int endExclusive = visible.size() - scrollOffset;
        int startIndex = Math.max(0, endExclusive - VISIBLE_ENTRIES);
        int y = 0;

        for (int index = startIndex; index < endExclusive; index++) {
            OrganizationDashboardPayload.ActivityLogView entry = visible.get(index);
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
                    8,
                    5,
                    74,
                    10,
                    categoryLabel(entry.categoryId()),
                    GuildEngineTheme.GOLD_MUTED,
                    0.64f
            ));

            row.addChild(new UiText(
                    frame,
                    88,
                    4,
                    150,
                    10,
                    actionLabel(entry.actionId()),
                    GuildEngineTheme.TEXT_PRIMARY,
                    0.72f
            ));

            row.addChild(new UiText(
                    frame,
                    88,
                    16,
                    330,
                    9,
                    detailLabel(entry),
                    GuildEngineTheme.TEXT_MUTED,
                    0.58f
            ));

            row.addChild(new UiText(
                    frame,
                    getWidth() - 162,
                    4,
                    154,
                    10,
                    actorLabel(entry),
                    GuildEngineTheme.TEXT_MUTED,
                    0.58f
            ).rightAligned());

            row.addChild(new UiText(
                    frame,
                    getWidth() - 162,
                    16,
                    154,
                    9,
                    timeLabel(entry),
                    GuildEngineTheme.TEXT_MUTED,
                    0.54f
            ).rightAligned());

            rowsHost.addChild(row);
            y += ROW_HEIGHT + ROW_GAP;
        }
    }

    private List<OrganizationDashboardPayload.ActivityLogView> visibleEntries() {
        if (CATEGORY_ALL.equals(categoryId)) {
            return entries;
        }

        return entries.stream()
                .filter(entry -> categoryId.equals(entry.categoryId()))
                .toList();
    }

    private Component categoryLabel(String categoryId) {
        if (CATEGORY_ALL.equals(categoryId)) {
            return Component.translatable("gui.guildengine.activity.category.all");
        }

        return Component.translatable(OrganizationActivityCategory.fromId(categoryId).translationKey());
    }

    private Component actionLabel(String actionId) {
        return Component.translatable(actionTranslationKey(actionId));
    }

    private static String actionTranslationKey(String actionId) {
        return switch (actionId == null ? "" : actionId) {
            case "organization_created" -> "gui.guildengine.activity.action.organization_created";
            case "member_invited" -> "gui.guildengine.activity.action.member_invited";
            case "invitation_cancelled" -> "gui.guildengine.activity.action.invitation_cancelled";
            case "member_joined_invitation" -> "gui.guildengine.activity.action.member_joined_invitation";
            case "member_joined_open" -> "gui.guildengine.activity.action.member_joined_open";
            case "member_left" -> "gui.guildengine.activity.action.member_left";
            case "member_removed" -> "gui.guildengine.activity.action.member_removed";
            case "member_role_changed" -> "gui.guildengine.activity.action.member_role_changed";
            case "role_permission_enabled" -> "gui.guildengine.activity.action.role_permission_enabled";
            case "role_permission_disabled" -> "gui.guildengine.activity.action.role_permission_disabled";
            case "role_created" -> "gui.guildengine.activity.action.role_created";
            case "role_renamed" -> "gui.guildengine.activity.action.role_renamed";
            case "role_deleted" -> "gui.guildengine.activity.action.role_deleted";
            case "friendly_fire_enabled" -> "gui.guildengine.activity.action.friendly_fire_enabled";
            case "friendly_fire_disabled" -> "gui.guildengine.activity.action.friendly_fire_disabled";
            case "recruitment_changed" -> "gui.guildengine.activity.action.recruitment_changed";
            case "member_limit_changed" -> "gui.guildengine.activity.action.member_limit_changed";
            case "organization_renamed" -> "gui.guildengine.activity.action.organization_renamed";
            case "leader_title_changed" -> "gui.guildengine.activity.action.leader_title_changed";
            case "motto_updated" -> "gui.guildengine.activity.action.motto_updated";
            case "emblem_updated" -> "gui.guildengine.activity.action.emblem_updated";
            case "tier_upgraded" -> "gui.guildengine.activity.action.tier_upgraded";
            case "standard_placed" -> "gui.guildengine.activity.action.standard_placed";
            case "standard_upgraded" -> "gui.guildengine.activity.action.standard_upgraded";
            case "standard_renamed" -> "gui.guildengine.activity.action.standard_renamed";
            case "treasury_deposited" -> "gui.guildengine.activity.action.treasury_deposited";
            case "treasury_withdrawn" -> "gui.guildengine.activity.action.treasury_withdrawn";
            case "alliance_proposed" -> "gui.guildengine.activity.action.alliance_proposed";
            case "alliance_received" -> "gui.guildengine.activity.action.alliance_received";
            case "alliance_formed" -> "gui.guildengine.activity.action.alliance_formed";
            case "alliance_declined" -> "gui.guildengine.activity.action.alliance_declined";
            case "alliance_cancelled" -> "gui.guildengine.activity.action.alliance_cancelled";
            case "alliance_ended" -> "gui.guildengine.activity.action.alliance_ended";
            case "mission_created_direct" -> "gui.guildengine.activity.action.mission_created_direct";
            case "mission_posted_open" -> "gui.guildengine.activity.action.mission_posted_open";
            case "mission_posted_competitive" -> "gui.guildengine.activity.action.mission_posted_competitive";
            case "mission_claimed" -> "gui.guildengine.activity.action.mission_claimed";
            case "mission_submitted" -> "gui.guildengine.activity.action.mission_submitted";
            case "mission_cancelled" -> "gui.guildengine.activity.action.mission_cancelled";
            case "mission_approved" -> "gui.guildengine.activity.action.mission_approved";
            case "mission_returned" -> "gui.guildengine.activity.action.mission_returned";
            case "chat_message_pinned" -> "gui.guildengine.activity.action.chat_message_pinned";
            case "chat_message_unpinned" -> "gui.guildengine.activity.action.chat_message_unpinned";
            default -> "gui.guildengine.activity.action.unknown";
        };
    }

    private Component detailLabel(OrganizationDashboardPayload.ActivityLogView entry) {
        String subject = entry.subject() == null ? "" : entry.subject();
        String detail = entry.detail() == null ? "" : entry.detail();

        if (entry.actionId().startsWith("role_permission_") && !detail.isBlank()) {
            try {
                return Component.translatable(
                        "gui.guildengine.activity.subject_detail",
                        detailText(subject),
                        Component.translatable(OrganizationPermission.fromId(detail).translationKey())
                );
            } catch (IllegalArgumentException ignored) {
            }
        }

        if (!subject.isBlank() && !detail.isBlank()) {
            return Component.translatable("gui.guildengine.activity.subject_detail", detailText(subject), detailText(detail));
        }

        if (!subject.isBlank()) {
            return detailText(subject);
        }

        if (!detail.isBlank()) {
            return detailText(detail);
        }

        return Component.translatable("gui.guildengine.activity.no_detail");
    }

    private static Component detailText(String value) {
        if (value == null || value.isBlank()) {
            return Component.empty();
        }

        String[] parts = value.split(" · ", -1);
        MutableComponent result = Component.empty();

        for (int index = 0; index < parts.length; index++) {
            if (index > 0) {
                result.append(Component.literal(" · "));
            }

            result.append(OrganizationRoleText.component(parts[index], parts[index]));
        }

        return result;
    }

    private Component actorLabel(OrganizationDashboardPayload.ActivityLogView entry) {
        if (entry.actorName() == null || entry.actorName().isBlank()) {
            return Component.translatable("gui.guildengine.activity.actor.system");
        }

        return Component.literal(entry.actorName());
    }

    private Component timeLabel(OrganizationDashboardPayload.ActivityLogView entry) {
        return Component.literal(TIME_FORMAT.format(Instant.ofEpochMilli(entry.createdAtMillis())));
    }

    private int maximumScrollOffset() {
        return Math.max(0, visibleEntries().size() - VISIBLE_ENTRIES);
    }
}
