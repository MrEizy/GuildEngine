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

public final class CreateOrganizationPanel extends UiSurface implements DashboardInputHandler {

    private final UiTextInput nameInput;
    private final UiTextInput mottoInput;
    private UiTextInput activeInput;
    private final UiText validationText;

    public CreateOrganizationPanel(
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
                frame, 22, 18, 400, 18,
                Component.translatable("gui.guildengine.create.title", payload.singularName()),
                GuildEngineTheme.GOLD, 1.45f
        ));
        addChild(new UiText(
                frame, 22, 45, 540, 12,
                Component.translatable("gui.guildengine.create.description"),
                GuildEngineTheme.TEXT_MUTED, 0.86f
        ));

        UiSurface form = new UiSurface(
                frame, 105, 70, 425, 172,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER
        );

        form.addChild(new UiText(
                frame, 17, 12, 320, 12,
                Component.translatable("gui.guildengine.create.name_field", payload.singularName().toUpperCase()),
                GuildEngineTheme.GOLD_MUTED, 0.78f
        ));
        nameInput = new UiTextInput(
                frame, 17, 27, 391, 25,
                Component.translatable("gui.guildengine.create.name_placeholder"),
                "", 32, ignored -> submit(), () -> focus(Field.NAME)
        );
        form.addChild(nameInput);

        form.addChild(new UiText(
                frame, 17, 59, 320, 12,
                Component.translatable("gui.guildengine.create.motto_field"),
                GuildEngineTheme.GOLD_MUTED, 0.78f
        ));
        mottoInput = new UiTextInput(
                frame, 17, 74, 391, 25,
                Component.translatable("gui.guildengine.create.motto_placeholder"),
                "", 64, ignored -> submit(), () -> focus(Field.MOTTO)
        );
        form.addChild(mottoInput);

        validationText = new UiText(
                frame, 18, 107, 373, 12,
                Component.translatable("gui.guildengine.create.hint"),
                GuildEngineTheme.TEXT_MUTED, 0.76f
        );
        form.addChild(validationText);
        form.addChild(new UiButton(
                frame, 209, 136, 88, 23,
                Component.translatable("gui.guildengine.cancel"), cancelAction
        ));
        form.addChild(new UiButton(
                frame, 303, 136, 105, 23,
                Component.translatable("gui.guildengine.create.action"), this::submit
        ));
        addChild(form);

        focus(Field.NAME);
    }

    private void focus(Field field) {
        nameInput.setSelected(field == Field.NAME);
        mottoInput.setSelected(field == Field.MOTTO);
        activeInput = field == Field.NAME ? nameInput : mottoInput;
    }

    private void submit() {
        String name = nameInput.value().strip();
        String motto = mottoInput.value().strip();

        if (name.length() < 3 || name.length() > 32) {
            validationText.setText(Component.translatable("gui.guildengine.create.invalid_name"));
            validationText.setTextColor(GuildEngineTheme.DANGER);
            return;
        }

        if (motto.length() > 64) {
            validationText.setText(Component.translatable("gui.guildengine.motto_editor.invalid"));
            validationText.setTextColor(GuildEngineTheme.DANGER);
            return;
        }

        validationText.setText(Component.translatable("gui.guildengine.create.saving"));
        validationText.setTextColor(GuildEngineTheme.JADE);
        ClientPacketDistributor.sendToServer(DashboardActionPayload.createOrganization(name, motto));
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return activeInput != null && activeInput.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return activeInput != null && activeInput.keyPressed(event);
    }

    private enum Field {
        NAME,
        MOTTO
    }
}
