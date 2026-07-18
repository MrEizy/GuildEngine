package net.zic.guildengine.client.ui.dashboard;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.AllianceSection;
import net.zic.guildengine.client.ui.ConfirmationAction;
import net.zic.guildengine.client.ui.DashboardInputHandler;
import net.zic.guildengine.client.ui.DashboardTab;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.TerritoryMapClientSession;
import net.zic.guildengine.client.ui.TerritoryMapDimensionViewCache;
import net.zic.guildengine.client.ui.TerritoryMapRequestScheduler;
import net.zic.guildengine.client.ui.TerritoryMapViewState;
import net.zic.guildengine.client.ui.core.GuildScreen;
import net.zic.guildengine.features.emblem.OrganizationEmblem;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.network.payload.RequestOrganizationDashboardPayload;

public final class DashboardRoot extends GuildScreen {

    private final UIFrame frame;
    private final OrganizationDashboardPayload payload;

    private final DashboardNavigationBar navigation;
    private final RenderableElement contentHost;

    private DashboardTab activeTab;
    private RenderableElement activePanel;
    private boolean confirmationVisible;

    private String editingRoleId = "";
    private String editingRoleName = "";
    private String selectedRoleId = "";
    private String selectedMissionId = "";
    private String selectedTerritoryAnchorId = "";
    private String editingTerritoryAnchorId = "";
    private String editingTerritoryAnchorName = "";
    private AllianceSection selectedAllianceSection = AllianceSection.ALLIES;
    private TerritoryMapViewState territoryMapViewState;
    private OrganizationEmblem creationEmblem = OrganizationEmblem.defaultEmblem();
    private String creationName = "";
    private String creationMotto = "";
    private String creationPresetId = "blank";

    public DashboardRoot(
            UIFrame frame,
            OrganizationDashboardPayload payload
    ) {
        this(frame, payload, DashboardTab.DASHBOARD);
    }

    public DashboardRoot(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            DashboardTab initialTab
    ) {
        this(frame, payload, initialTab, "", "");
    }

    public DashboardRoot(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            DashboardTab initialTab,
            String initialRoleId
    ) {
        this(frame, payload, initialTab, initialRoleId, "");
    }

    public DashboardRoot(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            DashboardTab initialTab,
            String initialRoleId,
            String initialMissionId
    ) {
        this(frame, payload, initialTab, initialRoleId, initialMissionId, AllianceSection.ALLIES);
    }

    public DashboardRoot(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            DashboardTab initialTab,
            String initialRoleId,
            String initialMissionId,
            AllianceSection initialAllianceSection
    ) {
        this(frame, payload, initialTab, initialRoleId, initialMissionId, initialAllianceSection, "");
    }

    public DashboardRoot(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            DashboardTab initialTab,
            String initialRoleId,
            String initialMissionId,
            AllianceSection initialAllianceSection,
            String initialTerritoryAnchorId
    ) {
        this(
                frame,
                payload,
                initialTab,
                initialRoleId,
                initialMissionId,
                initialAllianceSection,
                initialTerritoryAnchorId,
                null
        );
    }

    public DashboardRoot(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            DashboardTab initialTab,
            String initialRoleId,
            String initialMissionId,
            AllianceSection initialAllianceSection,
            String initialTerritoryAnchorId,
            TerritoryMapViewState initialTerritoryMapViewState
    ) {
        super(frame, GuildEngineTheme.DASHBOARD_WIDTH, GuildEngineTheme.DASHBOARD_HEIGHT);

        this.frame = frame;
        this.payload = payload;
        TerritoryMapClientSession.ensureCurrent();
        if (payload.openScreen()) {
            TerritoryMapRequestScheduler.cancelPending();
        }
        this.selectedRoleId = initialRoleId == null ? "" : initialRoleId;
        this.selectedMissionId = initialMissionId == null ? "" : initialMissionId;
        this.selectedAllianceSection = initialAllianceSection == null
                ? AllianceSection.ALLIES
                : initialAllianceSection;
        this.selectedTerritoryAnchorId = initialTerritoryAnchorId == null
                ? ""
                : initialTerritoryAnchorId;
        this.territoryMapViewState = initialTerritoryMapViewState == null
                ? TerritoryMapViewState.fromPayload(payload, true)
                : new TerritoryMapViewState(
                        payload.territoryMapDimensionId(),
                        payload.territoryMapCenterChunkX(),
                        payload.territoryMapCenterChunkZ(),
                        payload.territoryMapRadius(),
                        initialTerritoryMapViewState.zoomLevel(),
                        initialTerritoryMapViewState.followingPlayer(),
                        initialTerritoryMapViewState.modeId(),
                        initialTerritoryMapViewState.showWaypoints(),
                        initialTerritoryMapViewState.showPois(),
                        Math.max(payload.territoryMapRequestId(), initialTerritoryMapViewState.requestId())
                );
        TerritoryMapDimensionViewCache.remember(this.territoryMapViewState);


        addChild(new DashboardHeader(frame, payload));

        navigation = new DashboardNavigationBar(frame, payload, this::openUserTab);
        addChild(navigation);

        contentHost = new RenderableElement(frame, 0, 0);
        addChild(contentHost);

        openTab(safeInitialTab(initialTab));
    }

    public OrganizationDashboardPayload getPayload() {
        return payload;
    }

    public DashboardTab getActiveTab() {
        return activeTab;
    }

    public String getSelectedRoleId() {
        return selectedRoleId;
    }

    public String getSelectedMissionId() {
        return selectedMissionId;
    }

    public AllianceSection getSelectedAllianceSection() {
        return selectedAllianceSection;
    }

    public String getSelectedTerritoryAnchorId() {
        return selectedTerritoryAnchorId;
    }

    public TerritoryMapViewState getTerritoryMapViewState() {
        return territoryMapViewState;
    }

    public void requestTerritoryMapView(TerritoryMapViewState requestedState) {
        requestTerritoryMapView(requestedState, false);
    }

    private void requestTerritoryMapView(TerritoryMapViewState requestedState, boolean force) {
        if (requestedState == null) {
            return;
        }

        boolean mapWindowChanged = !requestedState.sameMapWindow(territoryMapViewState);
        if (!mapWindowChanged && !force) {
            territoryMapViewState = requestedState.withRequestId(territoryMapViewState.requestId());
            TerritoryMapDimensionViewCache.remember(territoryMapViewState);
            return;
        }

        TerritoryMapDimensionViewCache.remember(territoryMapViewState);
        territoryMapViewState = TerritoryMapRequestScheduler.enqueue(
                requestedState,
                payload.territoryMapRefreshCooldownMillis(),
                force
        );
        TerritoryMapDimensionViewCache.remember(territoryMapViewState);
    }

    public void refreshTerritoryMapForPlayerChunk(int chunkX, int chunkZ) {
        if (!territoryMapViewState.dimensionId().equals(payload.territoryMapPlayerDimensionId())) {
            return;
        }

        if (territoryMapViewState.followingPlayer()) {
            requestTerritoryMapView(territoryMapViewState.centredOnPlayer(chunkX, chunkZ), true);
            return;
        }

        requestTerritoryMapView(territoryMapViewState, true);
    }


    public DashboardTab getRefreshTab(OrganizationDashboardPayload updatedPayload) {
        if (activeTab == DashboardTab.CREATE && updatedPayload.hasOrganization()) {
            return DashboardTab.DASHBOARD;
        }

        if (activeTab == DashboardTab.RENAME
                || activeTab == DashboardTab.EDIT_MOTTO) {
            return DashboardTab.SETTINGS;
        }

        if (activeTab == DashboardTab.CREATE_ROLE || activeTab == DashboardTab.RENAME_ROLE || activeTab == DashboardTab.RENAME_LEADER_TITLE) {
            return DashboardTab.ROLES;
        }

        if (activeTab == DashboardTab.CREATE_MISSION) {
            return "create_mission".equals(updatedPayload.initialPanelId())
                    ? DashboardTab.CREATE_MISSION
                    : DashboardTab.MISSIONS;
        }

        if (activeTab == DashboardTab.CREATE_EMBLEM) {
            return DashboardTab.CREATE;
        }

        if (activeTab == DashboardTab.RENAME_TERRITORY_ANCHOR) {
            return DashboardTab.TERRITORY;
        }

        return safeInitialTab(activeTab);
    }

    public boolean charTyped(CharacterEvent event) {
        return activePanel instanceof DashboardInputHandler inputHandler
                && inputHandler.charTyped(event);
    }

    public boolean keyPressed(KeyEvent event) {
        return activePanel instanceof DashboardInputHandler inputHandler
                && inputHandler.keyPressed(event);
    }

    public void openTab(DashboardTab tab) {
        tab = safeInitialTab(tab);

        if (tab == activeTab && !confirmationVisible) {
            navigation.select(tab);
            return;
        }

        activePanel = createPanel(tab);
        contentHost.removeChildren();
        contentHost.addChild(activePanel);

        confirmationVisible = false;
        activeTab = tab;
        navigation.select(tab);
    }

    private void openUserTab(DashboardTab tab) {
        openTab(tab);
        requestPanelSnapshot(tab);
    }

    private void requestPanelSnapshot(DashboardTab tab) {
        String panelId = panelId(tab);
        if (panelId.isBlank()) {
            return;
        }
        ClientPacketDistributor.sendToServer(RequestOrganizationDashboardPayload.refreshPanel(panelId));
    }

    private String panelId(DashboardTab tab) {
        return switch (tab) {
            case DASHBOARD -> "dashboard";
            case MEMBERS -> "members";
            case RECRUIT -> "recruit";
            case INVITATIONS -> "invitations";
            case ROLES, CREATE_ROLE, RENAME_ROLE -> "roles";
            case CHAT -> "chat";
            case ACTIVITY_LOG -> "activity";
            case TREASURY -> "treasury";
            case MISSIONS -> "missions";
            case CREATE_MISSION -> "create_mission";
            case ALLIANCES -> "alliances";
            case TERRITORY, RENAME_TERRITORY_ANCHOR -> "territory";
            default -> "";
        };
    }

    private void openConfirmation(ConfirmationAction action) {
        activePanel = new ConfirmationPanel(
                frame,
                payload,
                action,
                () -> openTab(DashboardTab.SETTINGS)
        );

        contentHost.removeChildren();
        contentHost.addChild(activePanel);

        confirmationVisible = true;
        activeTab = DashboardTab.SETTINGS;
        navigation.select(DashboardTab.SETTINGS);
    }

    private RenderableElement createPanel(DashboardTab tab) {
        return switch (tab) {
            case DASHBOARD -> new DashboardHomePanel(frame, payload, this::openUserTab);
            case MEMBERS -> new MembersPanel(frame, payload);
            case RECRUIT -> new RecruitPanel(frame, payload);
            case INVITATIONS -> new InvitationsPanel(frame, payload);
            case TIERS -> new OrganizationTiersPanel(frame, payload);
            case ROLES -> new RolesPanel(
                    frame,
                    payload,
                    () -> openTab(DashboardTab.CREATE_ROLE),
                    this::openRenameRole,
                    () -> openTab(DashboardTab.RENAME_LEADER_TITLE),
                    selectedRoleId,
                    this::rememberSelectedRole
            );
            case SETTINGS -> new SettingsPanel(
                    frame,
                    payload,
                    this::openConfirmation,
                    this::openUserTab
            );
            case APPEARANCE -> new AppearancePanel(
                    frame,
                    payload,
                    () -> openTab(DashboardTab.SETTINGS)
            );
            case CHAT -> new ChatPanel(frame, payload);
            case ACTIVITY_LOG -> new ActivityLogPanel(
                    frame,
                    payload,
                    () -> openTab(DashboardTab.SETTINGS)
            );
            case TREASURY -> new TreasuryPanel(frame, payload);
            case MISSIONS -> new MissionsPanel(
                    frame,
                    payload,
                    () -> openUserTab(DashboardTab.CREATE_MISSION),
                    selectedMissionId,
                    this::rememberSelectedMission
            );
            case CREATE_MISSION -> new CreateMissionPanel(
                    frame,
                    payload,
                    () -> openTab(DashboardTab.MISSIONS)
            );
            case ALLIANCES -> new AlliancesPanel(
                    frame,
                    payload,
                    selectedAllianceSection,
                    this::rememberAllianceSection
            );
            case TERRITORY -> new TerritoryPanel(
                    frame,
                    payload,
                    selectedTerritoryAnchorId,
                    territoryMapViewState,
                    this::rememberSelectedTerritoryAnchor,
                    this::requestTerritoryMapView,
                    this::openRenameTerritoryAnchor
            );
            case EMBLEM -> new EmblemBuilderPanel(
                    frame,
                    payload,
                    () -> openTab(DashboardTab.DASHBOARD)
            );
            case CREATE -> new CreateOrganizationPanel(
                    frame,
                    payload,
                    creationEmblem,
                    creationName,
                    creationMotto,
                    creationPresetId,
                    () -> openTab(DashboardTab.CREATE_EMBLEM),
                    this::rememberCreationDraft,
                    () -> openTab(DashboardTab.DASHBOARD)
            );
            case CREATE_EMBLEM -> new EmblemBuilderPanel(
                    frame,
                    payload,
                    creationEmblem,
                    "",
                    () -> openTab(DashboardTab.CREATE),
                    emblem -> {
                        creationEmblem = emblem;
                        openTab(DashboardTab.CREATE);
                    }
            );
            case RENAME -> new RenameOrganizationPanel(
                    frame,
                    payload,
                    () -> openTab(DashboardTab.SETTINGS)
            );
            case RENAME_LEADER_TITLE -> new RenameLeaderTitlePanel(
                    frame,
                    payload,
                    () -> openTab(DashboardTab.ROLES)
            );
            case EDIT_MOTTO -> new EditMottoPanel(
                    frame,
                    payload,
                    () -> openTab(DashboardTab.SETTINGS)
            );
            case CREATE_ROLE -> new CreateRolePanel(
                    frame,
                    payload,
                    () -> openTab(DashboardTab.ROLES)
            );
            case RENAME_ROLE -> new RenameRolePanel(
                    frame,
                    payload,
                    editingRoleId,
                    editingRoleName,
                    () -> openTab(DashboardTab.ROLES)
            );
            case RENAME_TERRITORY_ANCHOR -> new RenameTerritoryAnchorPanel(
                    frame,
                    payload,
                    editingTerritoryAnchorId,
                    editingTerritoryAnchorName,
                    () -> openTab(DashboardTab.TERRITORY)
            );
        };
    }

    private void rememberCreationDraft(CreateOrganizationPanel.Draft draft) {
        if (draft == null) {
            return;
        }
        creationName = draft.name() == null ? "" : draft.name();
        creationMotto = draft.motto() == null ? "" : draft.motto();
        creationPresetId = draft.presetId() == null || draft.presetId().isBlank() ? "blank" : draft.presetId();
    }

    private void rememberSelectedRole(String roleId) {
        selectedRoleId = roleId == null ? "" : roleId;
    }

    private void rememberSelectedMission(String missionId) {
        selectedMissionId = missionId == null ? "" : missionId;
    }

    private void rememberAllianceSection(AllianceSection section) {
        selectedAllianceSection = section == null ? AllianceSection.ALLIES : section;
    }

    private void rememberSelectedTerritoryAnchor(String anchorId) {
        selectedTerritoryAnchorId = anchorId == null ? "" : anchorId;
    }

    private void openRenameRole(OrganizationDashboardPayload.RoleView role) {
        editingRoleId = role.roleId();
        editingRoleName = role.displayName();
        selectedRoleId = role.roleId();
        openTab(DashboardTab.RENAME_ROLE);
    }

    private void openRenameTerritoryAnchor(OrganizationDashboardPayload.TerritoryAnchorView anchor) {
        editingTerritoryAnchorId = anchor.anchorId();
        editingTerritoryAnchorName = anchor.displayName();
        selectedTerritoryAnchorId = anchor.anchorId();
        openTab(DashboardTab.RENAME_TERRITORY_ANCHOR);
    }

    private DashboardTab safeInitialTab(DashboardTab tab) {
        if (tab == DashboardTab.CREATE) {
            return payload.hasOrganization() ? DashboardTab.DASHBOARD : tab;
        }

        if (!payload.hasOrganization()) {
            return switch (tab) {
                case DASHBOARD, RECRUIT, INVITATIONS, SETTINGS, APPEARANCE, CREATE, CREATE_EMBLEM -> tab;
                default -> DashboardTab.DASHBOARD;
            };
        }

        if (tab == DashboardTab.RENAME_LEADER_TITLE && !payload.viewerIsOwner()) {
            return DashboardTab.SETTINGS;
        }

        if ((tab == DashboardTab.RENAME || tab == DashboardTab.EDIT_MOTTO)
                && !payload.viewerHasPermission(net.zic.guildengine.organization.OrganizationPermission.CHANGE_SETTINGS)) {
            return DashboardTab.SETTINGS;
        }

        if (tab == DashboardTab.TIERS
                && !payload.viewerHasPermission(net.zic.guildengine.organization.OrganizationPermission.UPGRADE_ORGANIZATION)) {
            return DashboardTab.DASHBOARD;
        }

        if ((tab == DashboardTab.CREATE_ROLE || tab == DashboardTab.RENAME_ROLE)
                && !payload.viewerHasPermission(net.zic.guildengine.organization.OrganizationPermission.MANAGE_ROLES)) {
            return DashboardTab.ROLES;
        }

        if (tab == DashboardTab.ACTIVITY_LOG
                && !payload.viewerHasPermission(net.zic.guildengine.organization.OrganizationPermission.VIEW_ACTIVITY_LOG)) {
            return DashboardTab.SETTINGS;
        }

        if (tab == DashboardTab.CREATE_MISSION
                && (!payload.featureEnabled(OrganizationDashboardPayload.FEATURE_MISSIONS)
                || !payload.viewerHasPermission(net.zic.guildengine.organization.OrganizationPermission.ASSIGN_MISSIONS))) {
            return DashboardTab.DASHBOARD;
        }

        if (tab == DashboardTab.RENAME_TERRITORY_ANCHOR
                && (!payload.featureEnabled(OrganizationDashboardPayload.FEATURE_TERRITORY)
                || !payload.viewerHasPermission(net.zic.guildengine.organization.OrganizationPermission.CLAIM_TERRITORY))) {
            return DashboardTab.DASHBOARD;
        }

        if (tab == DashboardTab.EMBLEM
                && !payload.featureEnabled(OrganizationDashboardPayload.FEATURE_EMBLEMS)) {
            return DashboardTab.DASHBOARD;
        }

        if ((tab == DashboardTab.CHAT && !payload.featureEnabled(OrganizationDashboardPayload.FEATURE_CHAT))
                || (tab == DashboardTab.TREASURY && !payload.featureEnabled(OrganizationDashboardPayload.FEATURE_TREASURY))
                || (tab == DashboardTab.MISSIONS && !payload.featureEnabled(OrganizationDashboardPayload.FEATURE_MISSIONS))
                || (tab == DashboardTab.ALLIANCES && !payload.featureEnabled(OrganizationDashboardPayload.FEATURE_ALLIANCES))
                || (tab == DashboardTab.TERRITORY && !payload.featureEnabled(OrganizationDashboardPayload.FEATURE_TERRITORY))) {
            return DashboardTab.DASHBOARD;
        }

        return tab;
    }

}
