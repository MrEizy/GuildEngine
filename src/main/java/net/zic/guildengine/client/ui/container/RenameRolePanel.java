package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.DashboardInputHandler;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.client.ui.element.UiTextInput;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.OrganizationRoleText;

public final class RenameRolePanel extends UiSurface implements DashboardInputHandler {

    private final UiTextInput roleNameInput;
    private final UiText validationText;

    public RenameRolePanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            String roleId,
            String currentName,
            Runnable cancelAction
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
                22,
                18,
                420,
                18,
                Component.translatable("gui.guildengine.role_editor.rename_title"),
                GuildEngineTheme.GOLD,
                1.45f
        ));

        if (!payload.hasOrganization() || !mayRenameRole(payload, roleId)) {
            addChild(new UiText(
                    frame,
                    22,
                    55,
                    480,
                    14,
                    Component.translatable("gui.guildengine.role_editor.rename_owner_only"),
                    GuildEngineTheme.TEXT_MUTED,
                    0.9f
            ));
            roleNameInput = null;
            validationText = null;
            return;
        }

        addChild(new UiText(
                frame,
                22,
                45,
                565,
                12,
                Component.translatable(
                        "gui.guildengine.role_editor.rename_description",
                        OrganizationRoleText.component(currentName, "gui.guildengine.role.member")
                ),
                GuildEngineTheme.TEXT_MUTED,
                0.86f
        ));

        UiSurface form = new UiSurface(
                frame,
                105,
                82,
                425,
                130,
                GuildEngineTheme.PANEL_RAISED,
                GuildEngineTheme.BORDER
        );

        form.addChild(new UiText(
                frame,
                17,
                16,
                320,
                12,
                Component.translatable("gui.guildengine.role_editor.rename_field"),
                GuildEngineTheme.GOLD_MUTED,
                0.78f
        ));

        roleNameInput = new UiTextInput(
                frame,
                17,
                36,
                391,
                29,
                Component.translatable("gui.guildengine.role_editor.rename_placeholder"),
                OrganizationRoleText.editableValue(currentName),
                20,
                name -> submit(roleId, name)
        );
        roleNameInput.setSelected(true);
        form.addChild(roleNameInput);

        validationText = new UiText(
                frame,
                18,
                73,
                373,
                12,
                Component.translatable("gui.guildengine.role_editor.rename_hint"),
                GuildEngineTheme.TEXT_MUTED,
                0.76f
        );
        form.addChild(validationText);

        form.addChild(new UiButton(frame, 209, 98, 88, 23, Component.translatable("gui.guildengine.cancel"), cancelAction));
        form.addChild(new UiButton(
                frame,
                303,
                98,
                105,
                23,
                Component.translatable("gui.guildengine.rename"),
                () -> submit(roleId, roleNameInput.value())
        ));

        addChild(form);
    }

    private void submit(String roleId, String requestedName) {
        String name = requestedName.strip();

        if (name.length() < 2 || name.length() > 20) {
            validationText.setText(Component.translatable("gui.guildengine.role_editor.invalid"));
            validationText.setTextColor(GuildEngineTheme.DANGER);
            return;
        }

        validationText.setText(Component.translatable("gui.guildengine.role_editor.renaming"));
        validationText.setTextColor(GuildEngineTheme.JADE);
        ClientPacketDistributor.sendToServer(DashboardActionPayload.renameRole(roleId, name));
    }

    private static boolean mayRenameRole(OrganizationDashboardPayload payload, String roleId) {
        if (roleId == null || Organization.OWNER_ROLE_ID.equals(roleId)) {
            return false;
        }

        if (Organization.MEMBER_ROLE_ID.equals(roleId)) {
            return payload.viewerIsOwner();
        }

        OrganizationDashboardPayload.RoleView role = payload.roles().stream()
                .filter(option -> option.roleId().equals(roleId))
                .findFirst()
                .orElse(null);

        if (role == null) {
            return false;
        }

        if (payload.viewerIsOwner()) {
            return true;
        }

        return payload.viewerHasPermission(OrganizationPermission.MANAGE_ROLES)
                && payload.roles().stream()
                .filter(option -> option.roleId().equals(payload.viewerRoleId()))
                .findFirst()
                .map(viewerRole -> viewerRole.authorityScore() > role.authorityScore())
                .orElse(false);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return roleNameInput != null && roleNameInput.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return roleNameInput != null && roleNameInput.keyPressed(event);
    }
}
