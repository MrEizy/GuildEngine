package net.zic.guildengine.client.ui.dashboard;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.DashboardInputHandler;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.widgets.GEButton;
import net.zic.guildengine.client.ui.widgets.GEText;
import net.zic.guildengine.client.ui.widgets.GETextField;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.OrganizationRoleHierarchy;
import net.zic.guildengine.client.ui.widgets.GEPanel;

public final class CreateRolePanel extends DashboardPanel implements DashboardInputHandler {

    private final GETextField roleNameInput;
    private final GEText validationText;

    public CreateRolePanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            Runnable cancelAction
    ) {
        super(frame);

        addChild(new GEText(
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
            addChild(new GEText(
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

        if (!hasRoleCapacity(payload)) {
            addChild(new GEText(
                    frame,
                    22,
                    55,
                    540,
                    28,
                    Component.translatable(
                            "gui.guildengine.role_editor.limit_reached",
                            payload.organizationTier().maximumCustomRoles()
                    ),
                    GuildEngineTheme.TEXT_MUTED,
                    0.86f
            ));
            roleNameInput = null;
            validationText = null;
            return;
        }

        addChild(new GEText(
                frame,
                22,
                45,
                565,
                12,
                Component.translatable("gui.guildengine.role_editor.create_description"),
                GuildEngineTheme.TEXT_MUTED,
                0.86f
        ));

        GEPanel form = new GEPanel(
                frame,
                105,
                82,
                425,
                130,
                GuildEngineTheme.PANEL_RAISED,
                GuildEngineTheme.BORDER
        );

        form.addChild(new GEText(
                frame,
                17,
                16,
                320,
                12,
                Component.translatable("gui.guildengine.role_editor.field"),
                GuildEngineTheme.GOLD_MUTED,
                0.78f
        ));

        roleNameInput = new GETextField(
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

        validationText = new GEText(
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

        form.addChild(new GEButton(frame, 209, 98, 88, 23, Component.translatable("gui.guildengine.cancel"), cancelAction));
        form.addChild(new GEButton(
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


    private static boolean hasRoleCapacity(OrganizationDashboardPayload payload) {
        long intermediateRoles = payload.roles().stream()
                .filter(role -> !Organization.OWNER_ROLE_ID.equals(role.roleId()) && !Organization.MEMBER_ROLE_ID.equals(role.roleId()))
                .count();
        return intermediateRoles < payload.organizationTier().maximumCustomRoles();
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
