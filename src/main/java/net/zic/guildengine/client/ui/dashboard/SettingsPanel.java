package net.zic.guildengine.client.ui.dashboard;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.ConfirmationAction;
import net.zic.guildengine.client.ui.DashboardTab;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.widgets.GEButton;
import net.zic.guildengine.client.ui.widgets.GEText;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.RecruitmentMode;

import java.util.function.Consumer;
import net.zic.guildengine.client.ui.widgets.GEPanel;

public final class SettingsPanel extends DashboardPanel {

    public SettingsPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            Consumer<ConfirmationAction> openConfirmation,
            Consumer<DashboardTab> openTab
    ) {
        super(frame);

        addChild(new GEText(
                frame, 18, 16, 160, 18,
                Component.translatable("gui.guildengine.settings.title"),
                GuildEngineTheme.GOLD, 1.4f
        ));

        GEButton appearance = new GEButton(
                frame, 521, 15, 95, 25,
                Component.translatable("gui.guildengine.settings.appearance"),
                () -> openTab.accept(DashboardTab.APPEARANCE)
        );
        addChild(appearance);

        if (!payload.hasOrganization()) {
            addChild(new GEText(
                    frame, 18, 50, 430, 14,
                    Component.translatable("gui.guildengine.settings.no_organization", payload.singularName()),
                    GuildEngineTheme.TEXT_MUTED, 0.9f
            ));
            return;
        }

        boolean canChangeSettings = payload.viewerHasPermission(
                OrganizationPermission.CHANGE_SETTINGS
        );

        addChild(new GEText(
                frame, 18, 40, 226, 12,
                Component.translatable("gui.guildengine.settings.system_caption", payload.singularName()),
                GuildEngineTheme.TEXT_MUTED, 0.8f
        ));

        GEButton rename = new GEButton(
                frame, 252, 15, 70, 25,
                Component.translatable("gui.guildengine.settings.rename"),
                () -> openTab.accept(DashboardTab.RENAME)
        );
        rename.setDisabled(!canChangeSettings);
        addChild(rename);

        GEButton motto = new GEButton(
                frame, 327, 15, 72, 25,
                Component.translatable("gui.guildengine.settings.motto"),
                () -> openTab.accept(DashboardTab.EDIT_MOTTO)
        );
        motto.setDisabled(!canChangeSettings);
        addChild(motto);

        if (payload.viewerHasPermission(OrganizationPermission.VIEW_ACTIVITY_LOG)) {
            addChild(new GEButton(
                    frame, 404, 15, 112, 25,
                    Component.translatable("gui.guildengine.settings.activity"),
                    () -> openTab.accept(DashboardTab.ACTIVITY_LOG)
            ));
        }

        GEPanel rules = new GEPanel(
                frame, 18, 64, 386, 175,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER
        );

        rules.addChild(new GEText(
                frame, 12, 10, 180, 12,
                Component.translatable("gui.guildengine.settings.organization_rules"),
                GuildEngineTheme.GOLD_MUTED, 0.78f
        ));

        addSettingRow(
                frame, rules, 37,
                Component.translatable("gui.guildengine.settings.friendly_fire"),
                Component.translatable("gui.guildengine.settings.friendly_fire.description"),
                Component.translatable(payload.friendlyFire()
                        ? "gui.guildengine.state.on"
                        : "gui.guildengine.state.off"),
                canChangeSettings,
                () -> ClientPacketDistributor.sendToServer(
                        DashboardActionPayload.setFriendlyFire(!payload.friendlyFire())
                )
        );

        RecruitmentMode mode = RecruitmentMode.fromId(payload.recruitmentModeId());

        addSettingRow(
                frame, rules, 78,
                Component.translatable("gui.guildengine.settings.recruitment"),
                Component.translatable("gui.guildengine.settings.recruitment.description"),
                Component.translatable(mode.translationKey()),
                canChangeSettings,
                () -> ClientPacketDistributor.sendToServer(
                        DashboardActionPayload.setRecruitmentMode(mode.next().id())
                )
        );

        rules.addChild(new GEText(
                frame, 12, 128, 132, 12,
                Component.translatable("gui.guildengine.settings.member_limit"),
                GuildEngineTheme.TEXT_PRIMARY, 0.9f
        ));

        rules.addChild(new GEText(
                frame, 12, 144, 155, 10,
                Component.translatable(
                        "gui.guildengine.settings.member_caps",
                        payload.organizationTier().maximumMembers(),
                        payload.serverMaximumMembers()
                ),
                GuildEngineTheme.TEXT_MUTED, 0.72f
        ));

        GEButton decrease = new GEButton(
                frame, 237, 128, 31, 23,
                Component.translatable("gui.guildengine.control.decrease"),
                () -> ClientPacketDistributor.sendToServer(
                        DashboardActionPayload.setMemberLimit(payload.maximumMembers() - 1)
                )
        );
        decrease.setDisabled(
                !canChangeSettings
                        || payload.maximumMembers() <= Math.max(2, payload.memberCount())
        );
        rules.addChild(decrease);

        rules.addChild(new GEText(
                frame, 271, 135, 43, 12,
                Component.literal(Integer.toString(payload.maximumMembers())),
                GuildEngineTheme.JADE, 0.95f
        ).centered());

        GEButton increase = new GEButton(
                frame, 319, 128, 31, 23,
                Component.translatable("gui.guildengine.control.increase"),
                () -> ClientPacketDistributor.sendToServer(
                        DashboardActionPayload.setMemberLimit(payload.maximumMembers() + 1)
                )
        );
        increase.setDisabled(
                !canChangeSettings
                        || payload.maximumMembers() >= Math.min(
                                payload.organizationTier().maximumMembers(),
                                payload.serverMaximumMembers()
                        )
        );
        rules.addChild(increase);
        addChild(rules);

        GEPanel dangerZone = new GEPanel(
                frame, 421, 64, 195, 175,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER
        );

        dangerZone.addChild(new GEText(
                frame, 12, 10, 160, 12,
                Component.translatable("gui.guildengine.settings.danger_zone"),
                GuildEngineTheme.DANGER, 0.78f
        ));

        if (payload.viewerIsOwner()) {
            dangerZone.addChild(new GEText(
                    frame, 12, 39, 171, 39,
                    Component.translatable("gui.guildengine.settings.disband.description"),
                    GuildEngineTheme.TEXT_MUTED, 0.76f
            ));

            GEButton disband = new GEButton(
                    frame, 12, 112, 169, 25,
                    Component.translatable("gui.guildengine.settings.disband", payload.singularName()),
                    () -> openConfirmation.accept(ConfirmationAction.DISBAND)
            );
            disband.setDanger(true);
            dangerZone.addChild(disband);
        } else {
            dangerZone.addChild(new GEText(
                    frame, 12, 39, 171, 39,
                    Component.translatable("gui.guildengine.settings.leave.description"),
                    GuildEngineTheme.TEXT_MUTED, 0.76f
            ));

            GEButton leave = new GEButton(
                    frame, 12, 112, 169, 25,
                    Component.translatable("gui.guildengine.settings.leave", payload.singularName()),
                    () -> openConfirmation.accept(ConfirmationAction.LEAVE)
            );
            leave.setDanger(true);
            dangerZone.addChild(leave);
        }

        addChild(dangerZone);
    }

    private void addSettingRow(
            UIFrame frame,
            GEPanel parent,
            int y,
            Component label,
            Component description,
            Component value,
            boolean enabled,
            Runnable action
    ) {
        parent.addChild(new GEText(
                frame, 12, y, 150, 12,
                label, GuildEngineTheme.TEXT_PRIMARY, 0.9f
        ));
        parent.addChild(new GEText(
                frame, 12, y + 15, 160, 10,
                description, GuildEngineTheme.TEXT_MUTED, 0.7f
        ));

        GEButton button = new GEButton(frame, 223, y + 3, 127, 24, value, action);
        button.setDisabled(!enabled);
        parent.addChild(button);
    }
}
