package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.ConfirmationAction;
import net.zic.guildengine.client.ui.DashboardTab;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.RecruitmentMode;

import java.util.function.Consumer;

public final class SettingsPanel extends UiSurface {

    public SettingsPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            Consumer<ConfirmationAction> openConfirmation,
            Consumer<DashboardTab> openTab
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
                frame, 18, 16, 160, 18,
                Component.translatable("gui.guildengine.settings.title"),
                GuildEngineTheme.GOLD, 1.4f
        ));

        UiButton appearance = new UiButton(
                frame, 521, 15, 95, 25,
                Component.translatable("gui.guildengine.settings.appearance"),
                () -> openTab.accept(DashboardTab.APPEARANCE)
        );
        addChild(appearance);

        if (!payload.hasOrganization()) {
            addChild(new UiText(
                    frame, 18, 50, 430, 14,
                    Component.translatable("gui.guildengine.settings.no_organization", payload.singularName()),
                    GuildEngineTheme.TEXT_MUTED, 0.9f
            ));
            return;
        }

        boolean canChangeSettings = payload.viewerHasPermission(
                OrganizationPermission.CHANGE_SETTINGS
        );

        addChild(new UiText(
                frame, 18, 40, 226, 12,
                Component.translatable("gui.guildengine.settings.system_caption", payload.singularName()),
                GuildEngineTheme.TEXT_MUTED, 0.8f
        ));

        UiButton rename = new UiButton(
                frame, 252, 15, 70, 25,
                Component.translatable("gui.guildengine.settings.rename"),
                () -> openTab.accept(DashboardTab.RENAME)
        );
        rename.setDisabled(!canChangeSettings);
        addChild(rename);

        UiButton motto = new UiButton(
                frame, 327, 15, 72, 25,
                Component.translatable("gui.guildengine.settings.motto"),
                () -> openTab.accept(DashboardTab.EDIT_MOTTO)
        );
        motto.setDisabled(!canChangeSettings);
        addChild(motto);

        if (payload.viewerIsOwner()) {
            UiButton title = new UiButton(
                    frame, 404, 15, 112, 25,
                    Component.translatable("gui.guildengine.settings.leader_title"),
                    () -> openTab.accept(DashboardTab.RENAME_LEADER_TITLE)
            );
            addChild(title);
        }

        UiSurface rules = new UiSurface(
                frame, 18, 64, 386, 175,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER
        );

        rules.addChild(new UiText(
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

        rules.addChild(new UiText(
                frame, 12, 128, 132, 12,
                Component.translatable("gui.guildengine.settings.member_limit"),
                GuildEngineTheme.TEXT_PRIMARY, 0.9f
        ));

        rules.addChild(new UiText(
                frame, 12, 144, 155, 10,
                Component.translatable(
                        "gui.guildengine.settings.member_caps",
                        payload.organizationTier().maximumMembers(),
                        payload.serverMaximumMembers()
                ),
                GuildEngineTheme.TEXT_MUTED, 0.72f
        ));

        UiButton decrease = new UiButton(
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

        rules.addChild(new UiText(
                frame, 271, 135, 43, 12,
                Component.literal(Integer.toString(payload.maximumMembers())),
                GuildEngineTheme.JADE, 0.95f
        ).centered());

        UiButton increase = new UiButton(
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

        UiSurface dangerZone = new UiSurface(
                frame, 421, 64, 195, 175,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER
        );

        dangerZone.addChild(new UiText(
                frame, 12, 10, 160, 12,
                Component.translatable("gui.guildengine.settings.danger_zone"),
                GuildEngineTheme.DANGER, 0.78f
        ));

        if (payload.viewerIsOwner()) {
            dangerZone.addChild(new UiText(
                    frame, 12, 39, 171, 39,
                    Component.translatable("gui.guildengine.settings.disband.description"),
                    GuildEngineTheme.TEXT_MUTED, 0.76f
            ));

            UiButton disband = new UiButton(
                    frame, 12, 112, 169, 25,
                    Component.translatable("gui.guildengine.settings.disband", payload.singularName()),
                    () -> openConfirmation.accept(ConfirmationAction.DISBAND)
            );
            disband.setDanger(true);
            dangerZone.addChild(disband);
        } else {
            dangerZone.addChild(new UiText(
                    frame, 12, 39, 171, 39,
                    Component.translatable("gui.guildengine.settings.leave.description"),
                    GuildEngineTheme.TEXT_MUTED, 0.76f
            ));

            UiButton leave = new UiButton(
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
            UiSurface parent,
            int y,
            Component label,
            Component description,
            Component value,
            boolean enabled,
            Runnable action
    ) {
        parent.addChild(new UiText(
                frame, 12, y, 150, 12,
                label, GuildEngineTheme.TEXT_PRIMARY, 0.9f
        ));
        parent.addChild(new UiText(
                frame, 12, y + 15, 160, 10,
                description, GuildEngineTheme.TEXT_MUTED, 0.7f
        ));

        UiButton button = new UiButton(frame, 223, y + 3, 127, 24, value, action);
        button.setDisabled(!enabled);
        parent.addChild(button);
    }
}
