package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.List;
import java.util.function.Consumer;

public final class ScrollableMissionList extends UiSurface {

    private static final int VISIBLE_MISSIONS = 5;

    private final UIFrame frame;
    private final List<OrganizationDashboardPayload.MissionView> missions;
    private final Consumer<String> selectMission;
    private final RenderableElement rowsHost;
    private final UiText rangeText;

    private String selectedMissionId;
    private int scrollOffset;

    public ScrollableMissionList(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            List<OrganizationDashboardPayload.MissionView> missions,
            String selectedMissionId,
            Consumer<String> selectMission
    ) {
        super(frame, x, y, width, height, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);

        this.frame = frame;
        this.missions = List.copyOf(missions);
        this.selectedMissionId = selectedMissionId;
        this.selectMission = selectMission;
        this.rowsHost = new RenderableElement(frame, 0, 0);

        addChild(new UiText(frame, 10, 9, width - 20, 11, Component.translatable("gui.guildengine.missions.board"), GuildEngineTheme.TEXT_MUTED, 0.74f));

        rangeText = new UiText(
                frame, 10, height - 22, 80, 10, "", GuildEngineTheme.TEXT_MUTED, 0.67f
        );

        addChild(rowsHost);
        addChild(rangeText);
        addChild(new UiButton(frame, width - 64, height - 27, 26, 18, Component.translatable("gui.guildengine.control.up"), this::scrollUp));
        addChild(new UiButton(frame, width - 34, height - 27, 26, 18, Component.translatable("gui.guildengine.control.down"), this::scrollDown));
        addEventListener(EasyEvents.GLOBAL_MOUSE_SCROLL_EVENT, this::onMouseScrolled);

        ensureSelectedVisible();
        rebuildRows();
    }

    public void setSelectedMission(String missionId) {
        selectedMissionId = missionId;
        ensureSelectedVisible();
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

    private void ensureSelectedVisible() {
        for (int index = 0; index < missions.size(); index++) {
            if (!missions.get(index).missionId().equals(selectedMissionId)) {
                continue;
            }

            if (index < scrollOffset) {
                scrollOffset = index;
            } else if (index >= scrollOffset + VISIBLE_MISSIONS) {
                scrollOffset = index - VISIBLE_MISSIONS + 1;
            }
            return;
        }
    }

    private void rebuildRows() {
        rowsHost.removeChildren();

        int end = Math.min(missions.size(), scrollOffset + VISIBLE_MISSIONS);
        int y = 28;

        for (int index = scrollOffset; index < end; index++) {
            OrganizationDashboardPayload.MissionView mission = missions.get(index);
            Component label = Component.translatable("gui.guildengine.missions.list.item",
                    shortTitle(mission.title()), Component.translatable(shortStatusKey(mission.statusId())));

            MissionSelectButton button = new MissionSelectButton(
                    frame,
                    8,
                    y,
                    getWidth() - 16,
                    24,
                    label,
                    () -> selectMission.accept(mission.missionId())
            );
            button.setSelected(mission.missionId().equals(selectedMissionId));
            rowsHost.addChild(button);
            y += 27;
        }

        if (missions.isEmpty()) {
            rangeText.setText(Component.translatable("gui.guildengine.missions.no_missions"));
        } else {
            rangeText.setText(Component.translatable("gui.guildengine.pagination", scrollOffset + 1, end, missions.size()));
        }
    }

    private int maximumScrollOffset() {
        return Math.max(0, missions.size() - VISIBLE_MISSIONS);
    }

    private static String shortTitle(String title) {
        return title.length() <= 16 ? title : title.substring(0, 14) + "..";
    }

    private static String shortStatusKey(String statusId) {
        return switch (statusId) {
            case "open" -> "gui.guildengine.missions.short_status.open";
            case "ready_for_review" -> "gui.guildengine.missions.short_status.review";
            case "completed" -> "gui.guildengine.missions.short_status.done";
            case "cancelled" -> "gui.guildengine.missions.short_status.void";
            case "expired" -> "gui.guildengine.missions.short_status.expired";
            default -> "gui.guildengine.missions.short_status.assigned";
        };
    }

    private static final class MissionSelectButton extends UiButton {
        private boolean selected;

        private MissionSelectButton(
                UIFrame frame,
                int x,
                int y,
                int width,
                int height,
                Component label,
                Runnable action
        ) {
            super(frame, x, y, width, height, label, action);
        }

        @Override
        protected int getBackgroundColor() {
            return selected ? GuildEngineTheme.PANEL_HOVERED : super.getBackgroundColor();
        }

        @Override
        protected int getBorderColor() {
            return selected ? GuildEngineTheme.GOLD_DARK : super.getBorderColor();
        }

        @Override
        protected int getTextColor() {
            return selected ? GuildEngineTheme.GOLD : super.getTextColor();
        }

        private void setSelected(boolean selected) {
            this.selected = selected;
        }
    }
}
