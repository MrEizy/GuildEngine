package net.zic.guildengine.client.screen;

import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.screen.EasyScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.AllianceSection;
import net.zic.guildengine.client.ui.DashboardQuickAccessTarget;
import net.zic.guildengine.client.ui.DashboardTab;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.ScaledDashboardFrame;
import net.zic.guildengine.client.ui.TerritoryMapRequestScheduler;
import net.zic.guildengine.client.ui.TerritoryMapViewState;
import net.zic.guildengine.client.ui.dashboard.DashboardRoot;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class OrganizationDashboardScreen extends EasyScreen {

    private int lastTerritoryChunkX = Integer.MIN_VALUE;
    private int lastTerritoryChunkZ = Integer.MIN_VALUE;

    public OrganizationDashboardScreen(OrganizationDashboardPayload payload) {
        this(payload, DashboardQuickAccessTarget.tabFor(payload.initialPanelId()), "");
    }

    public OrganizationDashboardScreen(
            OrganizationDashboardPayload payload,
            DashboardTab initialTab,
            String selectedTerritoryAnchorId
    ) {
        super(
                Component.translatable("screen.guildengine.dashboard"),
                createFrame(
                        payload,
                        initialTab,
                        "",
                        "",
                        AllianceSection.ALLIES,
                        selectedTerritoryAnchorId,
                        null
                )
        );
    }

    private static UIFrame createFrame(
            OrganizationDashboardPayload payload,
            DashboardTab initialTab,
            String selectedRoleId,
            String selectedMissionId,
            AllianceSection selectedAllianceSection,
            String selectedTerritoryAnchorId,
            TerritoryMapViewState territoryMapViewState
    ) {
        GuildEngineTheme.applyClientPreferences();

        ScaledDashboardFrame frame = new ScaledDashboardFrame();

        frame.setPauseGame(false);
        frame.setRoot(new DashboardRoot(
                frame,
                payload,
                initialTab,
                selectedRoleId,
                selectedMissionId,
                selectedAllianceSection,
                selectedTerritoryAnchorId,
                territoryMapViewState
        ));

        return frame;
    }

    public void applyPayload(OrganizationDashboardPayload payload) {
        DashboardTab nextTab = DashboardTab.DASHBOARD;
        String selectedRoleId = "";
        String selectedMissionId = "";
        String selectedTerritoryAnchorId = "";
        AllianceSection selectedAllianceSection = AllianceSection.ALLIES;
        TerritoryMapViewState desiredTerritoryMapViewState = null;

        if (getUIFrame().getRoot() instanceof DashboardRoot root) {
            TerritoryMapViewState currentMapState = root.getTerritoryMapViewState();
            if (payload.territoryMapIncluded()
                    && payload.territoryMapRequestId() > 0L
                    && payload.territoryMapRequestId() < currentMapState.requestId()) {
                return;
            }
            payload = payload.mergedWithPreviousPanelData(root.getPayload());
            nextTab = root.getRefreshTab(payload);
            selectedRoleId = root.getSelectedRoleId();
            selectedMissionId = root.getSelectedMissionId();
            selectedAllianceSection = root.getSelectedAllianceSection();
            selectedTerritoryAnchorId = root.getSelectedTerritoryAnchorId();
            desiredTerritoryMapViewState = root.getTerritoryMapViewState();
        }

        UIFrame refreshedFrame = createFrame(
                payload,
                nextTab,
                selectedRoleId,
                selectedMissionId,
                selectedAllianceSection,
                selectedTerritoryAnchorId,
                desiredTerritoryMapViewState
        );

        setUIFrame(refreshedFrame);
        refreshedFrame.onWindowResize(Minecraft.getInstance());


        if (nextTab == DashboardTab.TERRITORY
                && desiredTerritoryMapViewState != null
                && !desiredTerritoryMapViewState.matches(payload)
                && refreshedFrame.getRoot() instanceof DashboardRoot root) {
            root.requestTerritoryMapView(desiredTerritoryMapViewState);
        }
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (getUIFrame().getRoot() instanceof DashboardRoot root
                && root.charTyped(event)) {
            return true;
        }

        return super.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (getUIFrame().getRoot() instanceof DashboardRoot root
                && root.keyPressed(event)) {
            return true;
        }

        return super.keyPressed(event);
    }

    @Override
    public void extractRenderState(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        TerritoryMapRequestScheduler.flush();
        requestLiveTerritorySnapshotWhenNeeded();

        graphics.fill(
                0,
                0,
                Minecraft.getInstance().getWindow().getGuiScaledWidth(),
                Minecraft.getInstance().getWindow().getGuiScaledHeight(),
                GuildEngineTheme.VEIL
        );

        getUIFrame().run(graphics, mouseX, mouseY, partialTick);
    }


    private void requestLiveTerritorySnapshotWhenNeeded() {
        Minecraft minecraft = Minecraft.getInstance();

        if (!(getUIFrame().getRoot() instanceof DashboardRoot root)
                || root.getActiveTab() != DashboardTab.TERRITORY
                || minecraft.player == null) {
            lastTerritoryChunkX = Integer.MIN_VALUE;
            lastTerritoryChunkZ = Integer.MIN_VALUE;
            return;
        }

        int chunkX = minecraft.player.blockPosition().getX() >> 4;
        int chunkZ = minecraft.player.blockPosition().getZ() >> 4;

        if (chunkX == lastTerritoryChunkX && chunkZ == lastTerritoryChunkZ) {
            return;
        }

        lastTerritoryChunkX = chunkX;
        lastTerritoryChunkZ = chunkZ;
        root.refreshTerritoryMapForPlayerChunk(chunkX, chunkZ);
    }
}
