package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.List;
import java.util.function.Consumer;


public final class ScrollableRoleList extends UiSurface {

    private static final int VISIBLE_ROLES_WITH_CREATE = 5;
    private static final int VISIBLE_ROLES_READ_ONLY = 6;

    private final UIFrame frame;
    private final List<OrganizationDashboardPayload.RoleView> roles;
    private final boolean owner;
    private final Consumer<String> selectRole;

    private final RenderableElement roleButtonsHost;
    private final UiText rangeText;
    private final UiButton createButton;

    private String selectedRoleId;
    private int scrollOffset;

    public ScrollableRoleList(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            List<OrganizationDashboardPayload.RoleView> roles,
            String selectedRoleId,
            boolean owner,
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
        this.owner = owner;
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
                owner ? 145 : 168,
                87,
                10,
                "",
                GuildEngineTheme.TEXT_MUTED,
                0.67f
        );

        UiButton older = new UiButton(
                frame,
                101,
                owner ? 140 : 163,
                26,
                17,
                Component.translatable("gui.guildengine.control.up"),
                this::scrollUp
        );

        UiButton newer = new UiButton(
                frame,
                130,
                owner ? 140 : 163,
                26,
                17,
                Component.translatable("gui.guildengine.control.down"),
                this::scrollDown
        );

        createButton = owner
                ? new UiButton(frame, 8, 160, 151, 20, Component.translatable("gui.guildengine.roles.new"), createRoleAction)
                : null;

        addEventListener(EasyEvents.GLOBAL_MOUSE_SCROLL_EVENT, this::onMouseScrolled);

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

    private void onMouseScrolled(EasyEvent event) {
        if (!(event instanceof EasyMouseEvent mouseEvent)) {
            return;
        }

        if (!isPointBounded(mouseEvent.getMouseX(), mouseEvent.getMouseY())) {
            return;
        }

        if (mouseEvent.getScrollY() > 0.0D) {
            scrollUp();
        } else if (mouseEvent.getScrollY() < 0.0D) {
            scrollDown();
        }
    }

    private void scrollUp() {
        if (scrollOffset > 0) {
            scrollOffset--;
            rebuildRoleButtons();
        }
    }

    private void scrollDown() {
        if (scrollOffset < maximumScrollOffset()) {
            scrollOffset++;
            rebuildRoleButtons();
        }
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
        return owner ? VISIBLE_ROLES_WITH_CREATE : VISIBLE_ROLES_READ_ONLY;
    }

    private int maximumScrollOffset() {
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
