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

public final class EditMottoPanel extends UiSurface implements DashboardInputHandler {

    private final UiTextInput mottoInput;
    private final UiText validationText;

    public EditMottoPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            Runnable cancelAction
    ) {
        super(
                frame, 8, 84,
                GuildEngineTheme.DASHBOARD_WIDTH - 16, 258,
                GuildEngineTheme.PANEL, GuildEngineTheme.BORDER
        );

        addChild(new UiText(
                frame, 22, 18, 420, 18,
                Component.translatable("gui.guildengine.motto_editor.title"),
                GuildEngineTheme.GOLD, 1.45f
        ));

        boolean editable = payload.hasOrganization()
                && payload.viewerHasPermission(OrganizationPermission.CHANGE_SETTINGS);

        if (!editable) {
            addChild(new UiText(
                    frame, 22, 56, 510, 14,
                    Component.translatable("gui.guildengine.motto_editor.no_permission"),
                    GuildEngineTheme.TEXT_MUTED, 0.9f
            ));
            mottoInput = null;
            validationText = null;
            return;
        }

        addChild(new UiText(
                frame, 22, 45, 540, 12,
                Component.translatable("gui.guildengine.motto_editor.description"),
                GuildEngineTheme.TEXT_MUTED, 0.86f
        ));

        UiSurface form = new UiSurface(
                frame, 105, 82, 425, 130,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER
        );

        form.addChild(new UiText(
                frame, 17, 16, 320, 12,
                Component.translatable("gui.guildengine.motto_editor.field"),
                GuildEngineTheme.GOLD_MUTED, 0.78f
        ));

        mottoInput = new UiTextInput(
                frame, 17, 36, 391, 29,
                Component.translatable("gui.guildengine.motto_editor.placeholder"),
                payload.motto(), 64, this::submit
        );
        mottoInput.setSelected(true);
        form.addChild(mottoInput);

        validationText = new UiText(
                frame, 18, 73, 373, 12,
                Component.translatable("gui.guildengine.motto_editor.hint"),
                GuildEngineTheme.TEXT_MUTED, 0.76f
        );
        form.addChild(validationText);

        form.addChild(new UiButton(
                frame, 209, 98, 88, 23,
                Component.translatable("gui.guildengine.cancel"), cancelAction
        ));
        form.addChild(new UiButton(
                frame, 303, 98, 105, 23,
                Component.translatable("gui.guildengine.save"),
                () -> submit(mottoInput.value())
        ));
        addChild(form);
    }

    private void submit(String requestedMotto) {
        String motto = requestedMotto.strip();

        if (motto.length() > 64) {
            validationText.setText(Component.translatable("gui.guildengine.motto_editor.invalid"));
            validationText.setTextColor(GuildEngineTheme.DANGER);
            return;
        }

        validationText.setText(Component.translatable("gui.guildengine.motto_editor.saving"));
        validationText.setTextColor(GuildEngineTheme.JADE);
        ClientPacketDistributor.sendToServer(DashboardActionPayload.setMotto(motto));
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return mottoInput != null && mottoInput.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return mottoInput != null && mottoInput.keyPressed(event);
    }
}
