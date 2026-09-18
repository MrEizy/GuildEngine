package net.zic.guildengine.client.ui.dashboard;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.widgets.GEButton;
import net.zic.guildengine.client.ui.widgets.GEText;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.OrganizationRoleHierarchy;

import java.util.List;
import java.util.function.Consumer;
import net.zic.guildengine.client.ui.widgets.GEPanel;

public final class RolesPanel extends DashboardPanel {

    private final UIFrame frame;
    private final OrganizationDashboardPayload payload;
    private final Consumer<OrganizationDashboardPayload.RoleView> renameRoleAction;
    private final Runnable renameLeaderTitleAction;
    private final Consumer<String> selectedRoleChanged;

    private final RenderableElement editorHost;
    private final ScrollableRoleList roleList;

    private String selectedRoleId;

    public RolesPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            Runnable createRoleAction,
            Consumer<OrganizationDashboardPayload.RoleView> renameRoleAction,
            Runnable renameLeaderTitleAction,
            String initialRoleId,
            Consumer<String> selectedRoleChanged
    ) {
        super(frame);

        this.frame = frame;
        this.payload = payload;
        this.renameRoleAction = renameRoleAction;
        this.renameLeaderTitleAction = renameLeaderTitleAction;
        this.selectedRoleChanged = selectedRoleChanged;

        addChild(new GEText(
                frame,
                18,
                16,
                300,
                18,
                Component.translatable("gui.guildengine.roles.title"),
                GuildEngineTheme.GOLD,
                1.4f
        ));

        if (!payload.hasOrganization()) {
            addChild(new GEText(
                    frame,
                    18,
                    50,
                    420,
                    14,
                    Component.translatable("gui.guildengine.roles.no_organization", payload.singularName()),
                    GuildEngineTheme.TEXT_MUTED,
                    0.9f
            ));

            roleList = null;
            editorHost = null;
            return;
        }

        addChild(new GEText(
                frame,
                18,
                39,
                520,
                12,
                Component.translatable(canManageRoles()
                        ? "gui.guildengine.roles.description.manager"
                        : "gui.guildengine.roles.description.member", payload.singularName()),
                GuildEngineTheme.TEXT_MUTED,
                0.84f
        ));

        if (canManageRoles() && !hasIntermediateRoleCapacity()) {
            addChild(new GEText(
                    frame,
                    406,
                    40,
                    210,
                    11,
                    Component.translatable(
                            "gui.guildengine.roles.limit_reached",
                            intermediateRoleCount(),
                            payload.organizationTier().maximumCustomRoles()
                    ),
                    GuildEngineTheme.GOLD_MUTED,
                    0.66f
            ).rightAligned());
        }

        List<OrganizationDashboardPayload.RoleView> roles = payload.roles();

        selectedRoleId = chooseInitialRole(roles, initialRoleId);

        roleList = new ScrollableRoleList(
                frame,
                18,
                60,
                167,
                187,
                roles,
                selectedRoleId,
                canCreateIntermediateRole(),
                createRoleAction,
                this::selectRole
        );

        editorHost = new RenderableElement(frame, 0, 0);

        addChild(roleList);
        addChild(editorHost);

        selectRole(selectedRoleId);
    }

    private void selectRole(String roleId) {
        OrganizationDashboardPayload.RoleView role = findRole(roleId);

        if (role == null) {
            return;
        }

        selectedRoleId = role.roleId();

        if (roleList != null) {
            roleList.setSelectedRole(selectedRoleId);
        }

        if (editorHost != null) {
            editorHost.removeChildren();
            editorHost.addChild(createRoleEditor(role));
        }

        selectedRoleChanged.accept(selectedRoleId);
    }

    private RenderableElement createRoleEditor(
            OrganizationDashboardPayload.RoleView role
    ) {
        GEPanel editor = new GEPanel(
                frame,
                195,
                60,
                421,
                187,
                GuildEngineTheme.PANEL_RAISED,
                GuildEngineTheme.BORDER
        );

        boolean ownerRole = Organization.OWNER_ROLE_ID.equals(role.roleId());
        boolean intermediate = isIntermediateRole(role.roleId());
        boolean editable = canManageRole(role);
        boolean renamable = canRenameRole(role);

        editor.addChild(new GEText(
                frame,
                12,
                10,
                180,
                13,
                role.displayComponent(),
                GuildEngineTheme.GOLD_MUTED,
                1.0f
        ));

        editor.addChild(new GEText(
                frame,
                12,
                28,
                205,
                11,
                roleTypeText(role),
                GuildEngineTheme.TEXT_MUTED,
                0.73f
        ));

        if (ownerRole && payload.viewerIsOwner()) {
            editor.addChild(new GEButton(
                    frame,
                    282,
                    8,
                    125,
                    21,
                    Component.translatable("gui.guildengine.settings.leader_title"),
                    renameLeaderTitleAction
            ));
        } else if (renamable) {
            editor.addChild(new GEButton(
                    frame,
                    intermediate ? 253 : 333,
                    8,
                    72,
                    21,
                    Component.translatable("gui.guildengine.rename"),
                    () -> renameRoleAction.accept(role)
            ));
        }

        if (intermediate && editable) {
            GEButton delete = new GEButton(
                    frame,
                    333,
                    8,
                    74,
                    21,
                    Component.translatable("gui.guildengine.roles.delete"),
                    () -> ClientPacketDistributor.sendToServer(
                            DashboardActionPayload.deleteRole(role.roleId())
                    )
            );

            delete.setDanger(true);
            editor.addChild(delete);
        }

        OrganizationPermission[] permissions = OrganizationPermission.values();

        for (int index = 0; index < permissions.length; index++) {
            OrganizationPermission permission = permissions[index];
            int column = index / 5;
            int row = index % 5;
            int x = 12 + column * 134;
            int y = 47 + row * 26;
            boolean enabled = role.hasPermission(permission);

            editor.addChild(new GEText(
                    frame,
                    x,
                    y + 7,
                    86,
                    11,
                    Component.translatable(permission.translationKey()),
                    GuildEngineTheme.TEXT_MUTED,
                    0.57f
            ));

            GEButton toggle = new GEButton(
                    frame,
                    x + 88,
                    y + 2,
                    39,
                    19,
                    Component.translatable(enabled ? "gui.guildengine.state.on" : "gui.guildengine.state.off"),
                    editable
                            ? () -> ClientPacketDistributor.sendToServer(
                                    DashboardActionPayload.setRolePermission(
                                            role.roleId(),
                                            permission.id(),
                                            !enabled
                                    )
                            )
                            : null
            );

            toggle.setDisabled(!editable);
            editor.addChild(toggle);
        }

        return editor;
    }

    private OrganizationDashboardPayload.RoleView findRole(String roleId) {
        return payload.roles().stream()
                .filter(role -> role.roleId().equals(roleId))
                .findFirst()
                .orElse(null);
    }

    private String chooseInitialRole(
            List<OrganizationDashboardPayload.RoleView> roles,
            String requestedRoleId
    ) {
        if (requestedRoleId != null && !requestedRoleId.isBlank()
                && roles.stream().anyMatch(role -> role.roleId().equals(requestedRoleId))) {
            return requestedRoleId;
        }

        return roles.stream()
                .filter(this::canManageRole)
                .map(OrganizationDashboardPayload.RoleView::roleId)
                .findFirst()
                .orElse(roles.isEmpty() ? "" : roles.getFirst().roleId());
    }

    private Component roleTypeText(OrganizationDashboardPayload.RoleView role) {
        if (Organization.OWNER_ROLE_ID.equals(role.roleId())) {
            return Component.translatable("gui.guildengine.roles.type.owner");
        }

        if (Organization.MEMBER_ROLE_ID.equals(role.roleId())) {
            return Component.translatable("gui.guildengine.roles.type.member");
        }

        return Component.translatable("gui.guildengine.roles.type.custom_authority", role.authorityScore());
    }

    private boolean canManageRoles() {
        return payload.viewerHasPermission(OrganizationPermission.MANAGE_ROLES);
    }

    private boolean canCreateIntermediateRole() {
        if (!hasIntermediateRoleCapacity()) {
            return false;
        }

        if (payload.viewerIsOwner()) {
            return true;
        }

        OrganizationDashboardPayload.RoleView viewerRole = findRole(payload.viewerRoleId());

        return canManageRoles()
                && viewerRole != null
                && viewerRole.authorityScore() > OrganizationRoleHierarchy.newIntermediateRoleAuthority();
    }

    private boolean hasIntermediateRoleCapacity() {
        return intermediateRoleCount() < payload.organizationTier().maximumCustomRoles();
    }

    private long intermediateRoleCount() {
        return payload.roles().stream().filter(role -> isIntermediateRole(role.roleId())).count();
    }

    private boolean canManageRole(OrganizationDashboardPayload.RoleView role) {
        if (Organization.OWNER_ROLE_ID.equals(role.roleId())) {
            return false;
        }

        if (payload.viewerIsOwner()) {
            return true;
        }

        OrganizationDashboardPayload.RoleView viewerRole = findRole(payload.viewerRoleId());

        return canManageRoles()
                && viewerRole != null
                && viewerRole.authorityScore() > role.authorityScore();
    }


    private boolean canRenameRole(OrganizationDashboardPayload.RoleView role) {
        if (Organization.MEMBER_ROLE_ID.equals(role.roleId())) {
            return payload.viewerIsOwner();
        }

        return isIntermediateRole(role.roleId()) && canManageRole(role);
    }

    private static boolean isIntermediateRole(String roleId) {
        return roleId != null
                && !Organization.OWNER_ROLE_ID.equals(roleId)
                && !Organization.MEMBER_ROLE_ID.equals(roleId);
    }
}
