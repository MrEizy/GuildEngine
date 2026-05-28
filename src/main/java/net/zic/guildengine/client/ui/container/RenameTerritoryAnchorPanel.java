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
import net.zic.guildengine.territory.TerritoryManager;

public final class RenameTerritoryAnchorPanel extends UiSurface implements DashboardInputHandler {

    private final UiTextInput nameInput;
    private final UiText validationText;

    public RenameTerritoryAnchorPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            String anchorId,
            String currentName,
            Runnable cancelAction
    ) {
        super(frame, 8, 84, GuildEngineTheme.DASHBOARD_WIDTH - 16, 258,
                GuildEngineTheme.PANEL, GuildEngineTheme.BORDER);

        addChild(new UiText(frame, 22, 18, 420, 18,
                Component.translatable("gui.guildengine.territory.rename.title"), GuildEngineTheme.GOLD, 1.45f));

        if (!payload.hasOrganization()
                || !payload.viewerHasPermission(OrganizationPermission.CLAIM_TERRITORY)
                || anchorId == null
                || anchorId.isBlank()) {
            addChild(new UiText(frame, 22, 55, 500, 14,
                    Component.translatable("gui.guildengine.territory.rename.no_permission"),
                    GuildEngineTheme.TEXT_MUTED, 0.9f));
            nameInput = null;
            validationText = null;
            return;
        }

        addChild(new UiText(frame, 22, 45, 570, 12,
                Component.translatable("gui.guildengine.territory.rename.description"),
                GuildEngineTheme.TEXT_MUTED, 0.86f));

        UiSurface form = new UiSurface(frame, 105, 82, 425, 130,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);

        form.addChild(new UiText(frame, 17, 16, 320, 12,
                Component.translatable("gui.guildengine.territory.rename.field"), GuildEngineTheme.GOLD_MUTED, 0.78f));

        nameInput = new UiTextInput(
                frame,
                17,
                36,
                391,
                29,
                Component.translatable("gui.guildengine.territory.rename.placeholder"),
                currentName,
                TerritoryManager.MAX_FLAG_NAME_LENGTH,
                name -> submit(anchorId, name)
        );
        nameInput.setSelected(true);
        form.addChild(nameInput);

        validationText = new UiText(frame, 18, 73, 373, 12,
                Component.translatable("gui.guildengine.territory.rename.hint"),
                GuildEngineTheme.TEXT_MUTED, 0.76f);
        form.addChild(validationText);

        form.addChild(new UiButton(frame, 209, 98, 88, 23, Component.translatable("gui.guildengine.cancel"), cancelAction));
        form.addChild(new UiButton(frame, 303, 98, 105, 23, Component.translatable("gui.guildengine.rename"),
                () -> submit(anchorId, nameInput.value())));

        addChild(form);
    }

    private void submit(String anchorId, String requestedName) {
        String name = requestedName == null ? "" : requestedName.strip();

        if (name.length() < TerritoryManager.MIN_FLAG_NAME_LENGTH
                || name.length() > TerritoryManager.MAX_FLAG_NAME_LENGTH) {
            validationText.setText(Component.translatable("gui.guildengine.territory.rename.invalid"));
            validationText.setTextColor(GuildEngineTheme.DANGER);
            return;
        }

        validationText.setText(Component.translatable("gui.guildengine.territory.rename.saving"));
        validationText.setTextColor(GuildEngineTheme.JADE);
        ClientPacketDistributor.sendToServer(DashboardActionPayload.renameTerritoryAnchor(anchorId, name));
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return nameInput != null && nameInput.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return nameInput != null && nameInput.keyPressed(event);
    }
}
