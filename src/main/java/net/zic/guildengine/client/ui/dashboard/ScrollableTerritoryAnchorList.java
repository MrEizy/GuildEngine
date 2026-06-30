package net.zic.guildengine.client.ui.dashboard;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.widgets.GEText;
import net.zic.guildengine.client.ui.widgets.GEButton;
import net.zic.guildengine.client.ui.widgets.GECard;
import net.zic.guildengine.client.ui.widgets.GEScrollList;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.function.Consumer;

public final class ScrollableTerritoryAnchorList extends GEScrollList {

    private static final int VISIBLE_ROWS = 1;

    private final OrganizationDashboardPayload payload;
    private final Consumer<String> selectedAnchorChanged;

    private String selectedAnchorId;

    public ScrollableTerritoryAnchorList(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            OrganizationDashboardPayload payload,
            String initialSelectedAnchorId,
            Consumer<String> selectedAnchorChanged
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
                5,
                30,
                Anchor.START
        );

        this.payload = payload;
        this.selectedAnchorId = initialSelectedAnchorId == null ? "" : initialSelectedAnchorId;
        this.selectedAnchorChanged = selectedAnchorChanged;

        addRangeText(8, height - 17, width - 74, 10, 0.60f);
        addScrollButtons(width - 57, height - 22, 22, 17, width - 29, height - 22);
        setEmptyTextY(13);
        rebuildRows();
    }

    private void selectAnchor(String anchorId) {
        selectedAnchorId = anchorId;
        selectedAnchorChanged.accept(anchorId);
        rebuildRows();
    }

    @Override
    protected int entryCount() {
        return payload.territoryAnchors().size();
    }

    @Override
    protected Component emptyMessage() {
        return Component.translatable("gui.guildengine.territory.no_standards");
    }

    @Override
    protected Component rangeMessage(int startInclusive, int endExclusive, int total) {
        return Component.translatable("gui.guildengine.page_count", startInclusive + 1, total);
    }

    @Override
    protected void addRow(int index, int y) {
        OrganizationDashboardPayload.TerritoryAnchorView anchor = payload.territoryAnchors().get(index);
        boolean selected = anchor.anchorId().equals(selectedAnchorId);
        GECard row = new GECard(frame, 6, y, getWidth() - 12, 28, selected);

        row.addChild(new GEText(frame, 7, 5, 88, 10,
                anchor.displayName(), selected ? GuildEngineTheme.GOLD : GuildEngineTheme.TEXT_PRIMARY, 0.64f));
        row.addChild(new GEText(frame, 7, 16, 90, 9,
                Component.translatable("gui.guildengine.territory.list.location", anchor.tier(), anchor.x(), anchor.z()),
                GuildEngineTheme.TEXT_MUTED, 0.53f));
        row.addChild(new GEButton(frame, getWidth() - 83, 5, 62, 18,
                Component.translatable(selected ? "gui.guildengine.territory.selected" : "gui.guildengine.territory.manage"),
                () -> selectAnchor(anchor.anchorId())));

        rowsHost.addChild(row);
    }
}
