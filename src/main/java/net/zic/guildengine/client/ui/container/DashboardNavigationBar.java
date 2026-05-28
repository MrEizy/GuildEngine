package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.DashboardTab;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.NavigationTabButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;


public final class DashboardNavigationBar extends UiSurface {

    private static final int LEFT_PADDING = 6;
    private static final int TAB_GAP = 3;

    private final Map<DashboardTab, NavigationTabButton> liveButtons =
            new EnumMap<>(DashboardTab.class);

    public DashboardNavigationBar(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            Consumer<DashboardTab> openTab
    ) {
        super(
                frame,
                8,
                35,
                GuildEngineTheme.DASHBOARD_WIDTH - 16,
                41,
                GuildEngineTheme.NAVIGATION,
                GuildEngineTheme.BORDER
        );

        List<TabDefinition> tabs = visibleTabs(payload);
        int width = tabWidth(tabs.size());
        int x = LEFT_PADDING;

        for (TabDefinition tab : tabs) {
            NavigationTabButton button = new NavigationTabButton(
                    frame,
                    x,
                    5,
                    width,
                    tab.label(),
                    tab.tab(),
                    openTab
            );

            liveButtons.put(tab.tab(), button);
            addChild(button);
            x += width + TAB_GAP;
        }
    }

    private List<TabDefinition> visibleTabs(OrganizationDashboardPayload payload) {
        List<TabDefinition> tabs = new ArrayList<>();
        tabs.add(new TabDefinition(
                DashboardTab.DASHBOARD,
                Component.translatable("gui.guildengine.nav.dashboard")
        ));

        if (!payload.hasOrganization()) {
            addFeatureTab(tabs, payload, OrganizationDashboardPayload.FEATURE_TERRITORY,
                    DashboardTab.TERRITORY, "gui.guildengine.nav.territory");
            tabs.add(new TabDefinition(
                    DashboardTab.SETTINGS,
                    Component.translatable("gui.guildengine.nav.settings")
            ));
            return tabs;
        }

        addFeatureTab(tabs, payload, OrganizationDashboardPayload.FEATURE_CHAT,
                DashboardTab.CHAT, "gui.guildengine.nav.chat");
        addFeatureTab(tabs, payload, OrganizationDashboardPayload.FEATURE_TREASURY,
                DashboardTab.TREASURY, "gui.guildengine.nav.treasury");
        addFeatureTab(tabs, payload, OrganizationDashboardPayload.FEATURE_MISSIONS,
                DashboardTab.MISSIONS, "gui.guildengine.nav.missions");
        addFeatureTab(tabs, payload, OrganizationDashboardPayload.FEATURE_ALLIANCES,
                DashboardTab.ALLIANCES, "gui.guildengine.nav.allies");
        addFeatureTab(tabs, payload, OrganizationDashboardPayload.FEATURE_TERRITORY,
                DashboardTab.TERRITORY, "gui.guildengine.nav.territory");

        tabs.add(new TabDefinition(
                DashboardTab.SETTINGS,
                Component.translatable("gui.guildengine.nav.settings")
        ));
        return tabs;
    }

    private void addFeatureTab(
            List<TabDefinition> tabs,
            OrganizationDashboardPayload payload,
            int feature,
            DashboardTab tab,
            String translationKey
    ) {
        if (payload.featureEnabled(feature)) {
            tabs.add(new TabDefinition(tab, Component.translatable(translationKey)));
        }
    }

    private int tabWidth(int tabCount) {
        if (tabCount <= 1) {
            return 86;
        }

        int available = getWidth() - LEFT_PADDING * 2 - TAB_GAP * (tabCount - 1);
        return available / tabCount;
    }

    public void select(DashboardTab tab) {
        for (Map.Entry<DashboardTab, NavigationTabButton> entry : liveButtons.entrySet()) {
            entry.getValue().setSelected(entry.getKey() == tab);
        }
    }

    private record TabDefinition(DashboardTab tab, Component label) {
    }
}
