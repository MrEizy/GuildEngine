package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.OrganizationRoleText;

import java.util.List;

public final class MembersPanel extends UiSurface {

    private final UIFrame frame;
    private final OrganizationDashboardPayload payload;
    private final RenderableElement dropdownHost;

    public MembersPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload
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

        this.frame = frame;
        this.payload = payload;
        this.dropdownHost = new RenderableElement(frame, 0, 0);
        this.dropdownHost.setZIndex(2000);

        addChild(new UiText(
                frame,
                18,
                16,
                280,
                18,
                Component.translatable("gui.guildengine.members.title"),
                GuildEngineTheme.GOLD,
                1.4f
        ));

        if (!payload.hasOrganization()) {
            addChild(new UiText(
                    frame,
                    18,
                    48,
                    420,
                    14,
                    Component.translatable("gui.guildengine.members.no_organization", payload.singularName()),
                    GuildEngineTheme.TEXT_MUTED,
                    0.9f
            ));
            return;
        }

        addChild(new UiText(
                frame,
                18,
                39,
                350,
                12,
                Component.translatable("gui.guildengine.members.description", payload.organizationName()),
                GuildEngineTheme.TEXT_MUTED,
                0.84f
        ));

        addChild(new UiText(
                frame,
                510,
                20,
                95,
                12,
                Component.translatable("gui.guildengine.value.fraction", payload.memberCount(), payload.maximumMembers()),
                GuildEngineTheme.JADE,
                0.9f
        ).rightAligned());

        int y = 67;
        int visibleMembers = Math.min(payload.members().size(), 5);

        for (int index = 0; index < visibleMembers; index++) {
            OrganizationDashboardPayload.MemberView member =
                    payload.members().get(index);

            UiSurface row = new UiSurface(
                    frame,
                    18,
                    y,
                    598,
                    31,
                    GuildEngineTheme.PANEL_RAISED,
                    GuildEngineTheme.BORDER
            );

            row.addChild(new UiText(
                    frame,
                    10,
                    10,
                    157,
                    12,
                    playerName(member.name()),
                    GuildEngineTheme.TEXT_PRIMARY,
                    0.9f
            ));

            Component roleName = member.owner()
                    ? OrganizationRoleText.component(payload.leaderTitle(), "gui.guildengine.role.owner")
                    : roleDisplayName(payload, member.roleId());

            if (!member.owner()
                    && payload.viewerHasPermission(OrganizationPermission.MANAGE_ROLES)
                    && mayManageTarget(payload, member.roleId())) {
                row.addChild(new UiButton(
                        frame,
                        174,
                        5,
                        168,
                        21,
                        roleName.copy().append("  ").append(Component.translatable("gui.guildengine.control.down")),
                        () -> openRoleDropdown(member)
                ));
            } else {
                row.addChild(new UiText(
                        frame,
                        174,
                        10,
                        168,
                        12,
                        roleName,
                        member.owner()
                                ? GuildEngineTheme.GOLD
                                : GuildEngineTheme.TEXT_MUTED,
                        0.84f
                ));
            }

            if (!member.owner()
                    && payload.viewerHasPermission(OrganizationPermission.REMOVE_MEMBERS)
                    && mayManageTarget(payload, member.roleId())) {

                UiButton remove = new UiButton(
                        frame,
                        505,
                        5,
                        80,
                        21,
                        Component.translatable("gui.guildengine.members.remove"),
                        () -> ClientPacketDistributor.sendToServer(
                                DashboardActionPayload.kickMember(member.playerId())
                        )
                );

                remove.setDanger(true);
                row.addChild(remove);
            }

            addChild(row);
            y += 37;
        }


        addChild(dropdownHost);
    }

    private void openRoleDropdown(OrganizationDashboardPayload.MemberView member) {
        List<OrganizationDashboardPayload.RoleView> assignableRoles =
                assignableRoles(payload);

        dropdownHost.removeChildren();
        dropdownHost.addChild(new MemberRoleDropdown(
                frame,
                174,
                61,
                member.name(),
                member.playerId(),
                member.roleId(),
                assignableRoles,
                this::closeRoleDropdown
        ));
    }

    private void closeRoleDropdown() {
        dropdownHost.removeChildren();
    }

    private static List<OrganizationDashboardPayload.RoleView> assignableRoles(
            OrganizationDashboardPayload payload
    ) {
        OrganizationDashboardPayload.RoleView viewerRole =
                findRole(payload, payload.viewerRoleId());

        return payload.roles().stream()
                .filter(role -> !Organization.OWNER_ROLE_ID.equals(role.roleId()))
                .filter(role -> payload.viewerIsOwner()
                        || (viewerRole != null && role.authorityScore() < viewerRole.authorityScore()))
                .toList();
    }

    private static boolean mayManageTarget(
            OrganizationDashboardPayload payload,
            String targetRoleId
    ) {
        if (!payload.viewerHasPermission(OrganizationPermission.MANAGE_ROLES)
                && !payload.viewerHasPermission(OrganizationPermission.REMOVE_MEMBERS)) {
            return false;
        }

        if (payload.viewerIsOwner()) {
            return true;
        }

        OrganizationDashboardPayload.RoleView viewerRole =
                findRole(payload, payload.viewerRoleId());

        OrganizationDashboardPayload.RoleView targetRole =
                findRole(payload, targetRoleId);

        return viewerRole != null
                && targetRole != null
                && viewerRole.authorityScore() > targetRole.authorityScore();
    }

    private static Component playerName(String value) {
        return value.isBlank()
                ? Component.translatable("gui.guildengine.member.unknown")
                : Component.literal(value);
    }

    private static Component roleDisplayName(
            OrganizationDashboardPayload payload,
            String roleId
    ) {
        OrganizationDashboardPayload.RoleView role = findRole(payload, roleId);
        return role == null ? Component.translatable("gui.guildengine.role.member") : role.displayComponent();
    }

    private static OrganizationDashboardPayload.RoleView findRole(
            OrganizationDashboardPayload payload,
            String roleId
    ) {
        return payload.roles().stream()
                .filter(role -> role.roleId().equals(roleId))
                .findFirst()
                .orElse(null);
    }
}
