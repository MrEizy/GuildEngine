package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.activity.OrganizationActivityCategory;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.OrganizationPermission;

public final class ActivityLogPanel extends UiSurface {

    private static final String CATEGORY_ALL = "all";

    public ActivityLogPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            Runnable back
    ) {
        super(
                frame,
                8,
                84,
                GuildEngineTheme.DASHBOARD_WIDTH - 16,
                258,
                GuildEngineTheme.PANEL,
                GuildEngineTheme.BORDER
        );

        addChild(new UiText(
                frame,
                18,
                16,
                260,
                18,
                Component.translatable("gui.guildengine.activity.title"),
                GuildEngineTheme.GOLD,
                1.4f
        ));

        addChild(new UiButton(
                frame,
                541,
                15,
                75,
                25,
                Component.translatable("gui.guildengine.control.back"),
                back
        ));

        if (!payload.hasOrganization()) {
            addChild(new UiText(
                    frame,
                    18,
                    50,
                    430,
                    14,
                    Component.translatable("gui.guildengine.activity.no_organization", payload.singularName()),
                    GuildEngineTheme.TEXT_MUTED,
                    0.9f
            ));
            return;
        }

        if (!payload.viewerHasPermission(OrganizationPermission.VIEW_ACTIVITY_LOG)) {
            addChild(new UiText(
                    frame,
                    18,
                    50,
                    430,
                    14,
                    Component.translatable("gui.guildengine.activity.no_permission"),
                    GuildEngineTheme.TEXT_MUTED,
                    0.9f
            ));
            return;
        }

        addChild(new UiText(
                frame,
                18,
                40,
                330,
                12,
                Component.translatable("gui.guildengine.activity.description", payload.organizationName()),
                GuildEngineTheme.TEXT_MUTED,
                0.8f
        ));

        ScrollableActivityLogList list = new ScrollableActivityLogList(
                frame,
                18,
                87,
                598,
                151,
                payload.activityLog()
        );
        addChild(list);

        addFilterButton(frame, list, 18, CATEGORY_ALL, Component.translatable("gui.guildengine.activity.category.all"));
        addFilterButton(frame, list, 84, OrganizationActivityCategory.MEMBERS.id(), Component.translatable(OrganizationActivityCategory.MEMBERS.translationKey()));
        addFilterButton(frame, list, 150, OrganizationActivityCategory.ROLES.id(), Component.translatable(OrganizationActivityCategory.ROLES.translationKey()));
        addFilterButton(frame, list, 216, OrganizationActivityCategory.SETTINGS.id(), Component.translatable(OrganizationActivityCategory.SETTINGS.translationKey()));
        addFilterButton(frame, list, 282, OrganizationActivityCategory.TERRITORY.id(), Component.translatable(OrganizationActivityCategory.TERRITORY.translationKey()));
        addFilterButton(frame, list, 348, OrganizationActivityCategory.TREASURY.id(), Component.translatable(OrganizationActivityCategory.TREASURY.translationKey()));
        addFilterButton(frame, list, 414, OrganizationActivityCategory.MISSIONS.id(), Component.translatable(OrganizationActivityCategory.MISSIONS.translationKey()));
        addFilterButton(frame, list, 480, OrganizationActivityCategory.ALLIANCES.id(), Component.translatable(OrganizationActivityCategory.ALLIANCES.translationKey()));
        addFilterButton(frame, list, 546, OrganizationActivityCategory.CHAT.id(), Component.translatable(OrganizationActivityCategory.CHAT.translationKey()));

        addChild(new UiButton(
                frame,
                430,
                239,
                87,
                18,
                Component.translatable("gui.guildengine.activity.older"),
                list::scrollOlder
        ));
        addChild(new UiButton(
                frame,
                529,
                239,
                87,
                18,
                Component.translatable("gui.guildengine.activity.latest"),
                list::scrollToLatest
        ));
    }

    private void addFilterButton(
            UIFrame frame,
            ScrollableActivityLogList list,
            int x,
            String categoryId,
            Component label
    ) {
        addChild(new UiButton(
                frame,
                x,
                61,
                62,
                20,
                label,
                () -> list.showCategory(categoryId)
        ));
    }
}
