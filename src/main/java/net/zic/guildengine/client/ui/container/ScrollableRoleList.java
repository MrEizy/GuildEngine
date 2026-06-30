package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.widgets.GEButton;
import net.zic.guildengine.client.ui.widgets.GEScrollList;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.List;
import java.util.function.Consumer;

public final class ScrollableRoleList extends GEScrollList {

    private static final int VISIBLE_ROLES_WITH_CREATE = 5;
    private static final int VISIBLE_ROLES_READ_ONLY = 6;

    private final List<OrganizationDashboardPayload.RoleView> roles;
    private final boolean canCreateRoles;
    private final Consumer<String> selectRole;

    private String selectedRoleId;

    public ScrollableRoleList(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            List<OrganizationDashboardPayload.RoleView> roles,
            String selectedRoleId,
            boolean canCreateRoles,
            Runnable createRoleAction,
            Consumer<String> selectRole
    ) {
        super(
                frame,
                x,
                y,
                width,
                height,
                GuildEngineTheme.PANEL_RAISED,
                GuildEngineTheme.BORDER,
                canCreateRoles ? VISIBLE_ROLES_WITH_CREATE : VISIBLE_ROLES_READ_ONLY,
                26,
                22,
                Anchor.START
        );

        this.roles = List.copyOf(roles);
        this.selectedRoleId = selectedRoleId;
        this.canCreateRoles = canCreateRoles;
        this.selectRole = selectRole;

        addTitle(10, 9, 145, Component.translatable("gui.guildengine.roles.hierarchy"));
        addRangeText(10, canCreateRoles ? 145 : 168, 87, 10, 0.67f);
        addScrollButtons(101, canCreateRoles ? 140 : 163, 26, 17, 130, canCreateRoles ? 140 : 163);

        if (canCreateRoles) {
            addChild(new GEButton(frame, 8, 160, 151, 20,
                    Component.translatable("gui.guildengine.roles.new"), createRoleAction));
        }

        ensureSelectedVisible();
        rebuildRows();
    }

    public void setSelectedRole(String roleId) {
        if (roleId != null && roleId.equals(selectedRoleId)) {
            return;
        }

        selectedRoleId = roleId;
        ensureSelectedVisible();
        rebuildRows();
    }

    private void ensureSelectedVisible() {
        for (int index = 0; index < roles.size(); index++) {
            if (roles.get(index).roleId().equals(selectedRoleId)) {
                ensureIndexVisible(index);
                return;
            }
        }
    }

    @Override
    protected int entryCount() {
        return roles.size();
    }

    @Override
    protected Component emptyMessage() {
        return Component.translatable("gui.guildengine.roles.empty");
    }

    @Override
    protected void addRow(int index, int y) {
        OrganizationDashboardPayload.RoleView role = roles.get(index);
        GEButton roleButton = new GEButton(
                frame,
                8,
                y,
                151,
                20,
                role.displayComponent(),
                () -> selectRole.accept(role.roleId())
        );
        roleButton.setSelected(role.roleId().equals(selectedRoleId));
        rowsHost.addChild(roleButton);
    }
}
