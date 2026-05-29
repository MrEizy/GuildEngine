package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.List;
import java.util.function.Consumer;


public final class ScrollableRoleList extends AbstractScrollableSurface {

    private static final int VISIBLE_ROLES_WITH_CREATE = 5;
    private static final int VISIBLE_ROLES_READ_ONLY = 6;

    private final UIFrame frame;
    private final List<OrganizationDashboardPayload.RoleView> roles;
    private final boolean canCreateRoles;
    private final Consumer<String> selectRole;

    private final RenderableElement roleButtonsHost;
    private final UiText rangeText;
    private final UiButton createButton;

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
                GuildEngineTheme.BORDER
        );

        this.frame = frame;
        this.roles = List.copyOf(roles);
        this.selectedRoleId = selectedRoleId;
        this.canCreateRoles = canCreateRoles;
        this.selectRole = selectRole;
        this.roleButtonsHost = new RenderableElement(frame, 0, 0);

        addChild(new UiText(
                frame,
                10,
                9,
                145,
                12,
                Component.translatable("gui.guildengine.roles.hierarchy"),
                GuildEngineTheme.TEXT_MUTED,
                0.74f
        ));

        rangeText = new UiText(
                frame,
                10,
                canCreateRoles ? 145 : 168,
                87,
                10,
                "",
                GuildEngineTheme.TEXT_MUTED,
                0.67f
        );

        UiButton older = new UiButton(
                frame,
                101,
                canCreateRoles ? 140 : 163,
                26,
                17,
                Component.translatable("gui.guildengine.control.up"),
                this::scrollUp
        );

        UiButton newer = new UiButton(
                frame,
                130,
                canCreateRoles ? 140 : 163,
                26,
                17,
                Component.translatable("gui.guildengine.control.down"),
                this::scrollDown
        );

        createButton = canCreateRoles
                ? new UiButton(frame, 8, 160, 151, 20, Component.translatable("gui.guildengine.roles.new"), createRoleAction)
                : null;


        addChild(roleButtonsHost);
        addChild(rangeText);
        addChild(older);
        addChild(newer);

        if (createButton != null) {
            addChild(createButton);
        }

        ensureSelectedVisible();
        rebuildRoleButtons();
    }

    public void setSelectedRole(String roleId) {
        if (roleId != null && roleId.equals(selectedRoleId)) {
            return;
        }

        selectedRoleId = roleId;
        ensureSelectedVisible();
        rebuildRoleButtons();
    }

    private void ensureSelectedVisible() {
        int selectedIndex = -1;

        for (int index = 0; index < roles.size(); index++) {
            if (roles.get(index).roleId().equals(selectedRoleId)) {
                selectedIndex = index;
                break;
            }
        }

        if (selectedIndex < 0) {
            return;
        }

        int visible = visibleRoleCount();

        if (selectedIndex < scrollOffset) {
            scrollOffset = selectedIndex;
        } else if (selectedIndex >= scrollOffset + visible) {
            scrollOffset = selectedIndex - visible + 1;
        }
    }

    private void rebuildRoleButtons() {
        roleButtonsHost.removeChildren();

        int visible = visibleRoleCount();
        int endExclusive = Math.min(roles.size(), scrollOffset + visible);
        int y = 26;

        for (int index = scrollOffset; index < endExclusive; index++) {
            OrganizationDashboardPayload.RoleView role = roles.get(index);

            RoleSelectButton roleButton = new RoleSelectButton(
                    frame,
                    8,
                    y,
                    151,
                    20,
                    role.displayComponent(),
                    () -> selectRole.accept(role.roleId())
            );

            roleButton.setSelected(role.roleId().equals(selectedRoleId));
            roleButtonsHost.addChild(roleButton);
            y += 22;
        }

        if (roles.isEmpty()) {
            rangeText.setText(Component.translatable("gui.guildengine.roles.empty"));
        } else {
            rangeText.setText(Component.translatable("gui.guildengine.pagination", scrollOffset + 1, endExclusive, roles.size()));
        }
    }

    private int visibleRoleCount() {
        return canCreateRoles ? VISIBLE_ROLES_WITH_CREATE : VISIBLE_ROLES_READ_ONLY;
    }

    @Override
    protected void refreshScrolledContent() {
        rebuildRoleButtons();
    }

    @Override
    protected int maximumScrollOffset() {
        return Math.max(0, roles.size() - visibleRoleCount());
    }

    private static final class RoleSelectButton extends UiButton {

        private boolean selected;

        private RoleSelectButton(
                UIFrame frame,
                int x,
                int y,
                int width,
                int height,
                Component label,
                Runnable action
        ) {
            super(frame, x, y, width, height, label, action);
        }

        @Override
        protected int getBackgroundColor() {
            return selected ? GuildEngineTheme.PANEL_HOVERED : super.getBackgroundColor();
        }

        @Override
        protected int getBorderColor() {
            return selected ? GuildEngineTheme.GOLD_DARK : super.getBorderColor();
        }

        @Override
        protected int getTextColor() {
            return selected ? GuildEngineTheme.GOLD : super.getTextColor();
        }

        private void setSelected(boolean selected) {
            this.selected = selected;
        }
    }
}
