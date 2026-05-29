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
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.OrganizationRoleHierarchy;

public final class CreateRolePanel extends UiSurface implements DashboardInputHandler {

    private final UiTextInput roleNameInput;
    private final UiText validationText;

    public CreateRolePanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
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
                400,
                18,
                Component.translatable("gui.guildengine.role_editor.create_title"),
                GuildEngineTheme.GOLD,
                1.45f
        ));

        if (!payload.hasOrganization() || !mayCreateRole(payload)) {
            addChild(new UiText(
                    frame,
                    22,
                    55,
                    450,
                    14,
                    Component.translatable("gui.guildengine.role_editor.owner_only"),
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
                Component.translatable("gui.guildengine.role_editor.create_description"),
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
                Component.translatable("gui.guildengine.role_editor.field"),
                GuildEngineTheme.GOLD_MUTED,
                0.78f
        ));

        roleNameInput = new UiTextInput(
                frame,
                17,
                36,
                391,
                29,
                Component.translatable("gui.guildengine.role_editor.placeholder"),
                "",
                20,
                this::submit
        );
        roleNameInput.setSelected(true);
        form.addChild(roleNameInput);

        validationText = new UiText(
                frame,
                18,
                73,
                373,
                12,
                Component.translatable("gui.guildengine.role_editor.hint"),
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
                Component.translatable("gui.guildengine.create.action"),
                () -> submit(roleNameInput.value())
        ));

        addChild(form);
    }

    private void submit(String requestedName) {
        String name = requestedName.strip();

        if (name.length() < 2 || name.length() > 20) {
            validationText.setText(Component.translatable("gui.guildengine.role_editor.invalid"));
            validationText.setTextColor(GuildEngineTheme.DANGER);
            return;
        }

        validationText.setText(Component.translatable("gui.guildengine.role_editor.creating"));
        validationText.setTextColor(GuildEngineTheme.JADE);
        ClientPacketDistributor.sendToServer(DashboardActionPayload.createRole(name));
    }

    private static boolean mayCreateRole(OrganizationDashboardPayload payload) {
        if (payload.viewerIsOwner()) {
            return true;
        }

        return payload.viewerHasPermission(OrganizationPermission.MANAGE_ROLES)
                && payload.roles().stream()
                .filter(role -> role.roleId().equals(payload.viewerRoleId()))
                .findFirst()
                .map(role -> role.authorityScore() > OrganizationRoleHierarchy.newIntermediateRoleAuthority())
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
