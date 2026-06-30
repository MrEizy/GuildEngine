package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.widgets.GEButton;
import net.zic.guildengine.client.ui.widgets.GEScrollList;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.List;
import java.util.function.Consumer;

public final class ScrollableMissionList extends GEScrollList {

    private static final int VISIBLE_MISSIONS = 5;

    private final List<OrganizationDashboardPayload.MissionView> missions;
    private final Consumer<String> selectMission;

    private String selectedMissionId;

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
        super(
                frame,
                x,
                y,
                width,
                height,
                GuildEngineTheme.PANEL_RAISED,
                GuildEngineTheme.BORDER,
                VISIBLE_MISSIONS,
                28,
                27,
                Anchor.START
        );

        this.missions = List.copyOf(missions);
        this.selectedMissionId = selectedMissionId;
        this.selectMission = selectMission;

        addTitle(10, 9, width - 20, Component.translatable("gui.guildengine.missions.board"));
        addRangeText(10, height - 22, 80, 10, 0.67f);
        addScrollButtons(width - 64, height - 27, 26, 18, width - 34, height - 27);

        ensureSelectedVisible();
        rebuildRows();
    }

    public void setSelectedMission(String missionId) {
        selectedMissionId = missionId;
        ensureSelectedVisible();
        rebuildRows();
    }

    private void ensureSelectedVisible() {
        for (int index = 0; index < missions.size(); index++) {
            if (missions.get(index).missionId().equals(selectedMissionId)) {
                ensureIndexVisible(index);
                return;
            }
        }
    }

    @Override
    protected int entryCount() {
        return missions.size();
    }

    @Override
    protected Component emptyMessage() {
        return Component.translatable("gui.guildengine.missions.no_missions");
    }

    @Override
    protected void addRow(int index, int y) {
        OrganizationDashboardPayload.MissionView mission = missions.get(index);
        Component label = Component.translatable(
                "gui.guildengine.missions.list.item",
                shortTitle(mission.title()),
                Component.translatable(shortStatusKey(mission.statusId()))
        );

        GEButton button = new GEButton(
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
    }

    private static String shortTitle(String title) {
        return title.length() <= 22 ? title : title.substring(0, 20) + "..";
    }

    private static String shortStatusKey(String statusId) {
        return switch (statusId) {
            case "open" -> "gui.guildengine.missions.short_status.open";
            case "pending_acceptance" -> "gui.guildengine.missions.short_status.pending";
            case "ready_for_review" -> "gui.guildengine.missions.short_status.review";
            case "completed" -> "gui.guildengine.missions.short_status.done";
            case "cancelled" -> "gui.guildengine.missions.short_status.void";
            case "expired" -> "gui.guildengine.missions.short_status.expired";
            default -> "gui.guildengine.missions.short_status.assigned";
        };
    }
}
