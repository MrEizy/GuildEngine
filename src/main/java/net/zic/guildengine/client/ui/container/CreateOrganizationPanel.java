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
import net.zic.guildengine.organization.preset.OrganizationPreset;

public final class CreateOrganizationPanel extends UiSurface implements DashboardInputHandler {

    private final UiTextInput nameInput;
    private final UiTextInput mottoInput;
    private final UiText selectedPresetText;
    private final UiText selectedPresetDescription;
    private UiTextInput activeInput;
    private final UiText validationText;
    private OrganizationPreset selectedPreset;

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

        selectedPreset = OrganizationPreset.BLANK;

        addChild(new UiText(
                frame, 22, 15, 400, 18,
                Component.translatable("gui.guildengine.create.title", payload.singularName()),
                GuildEngineTheme.GOLD, 1.4f
        ));
        addChild(new UiText(
                frame, 22, 39, 570, 12,
                Component.translatable("gui.guildengine.create.description"),
                GuildEngineTheme.TEXT_MUTED, 0.83f
        ));

        UiSurface form = new UiSurface(
                frame, 18, 60, 598, 187,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER
        );

        form.addChild(new UiText(
                frame, 16, 12, 250, 12,
                Component.translatable("gui.guildengine.create.name_field", payload.singularName().toUpperCase()),
                GuildEngineTheme.GOLD_MUTED, 0.76f
        ));
        nameInput = new UiTextInput(
                frame, 16, 27, 264, 25,
                Component.translatable("gui.guildengine.create.name_placeholder"),
                "", 32, ignored -> submit(), () -> focus(Field.NAME)
        );
        form.addChild(nameInput);

        form.addChild(new UiText(
                frame, 16, 59, 250, 12,
                Component.translatable("gui.guildengine.create.motto_field"),
                GuildEngineTheme.GOLD_MUTED, 0.76f
        ));
        mottoInput = new UiTextInput(
                frame, 16, 74, 264, 25,
                Component.translatable("gui.guildengine.create.motto_placeholder"),
                "", 64, ignored -> submit(), () -> focus(Field.MOTTO)
        );
        form.addChild(mottoInput);

        validationText = new UiText(
                frame, 16, 108, 264, 24,
                Component.translatable("gui.guildengine.create.hint"),
                GuildEngineTheme.TEXT_MUTED, 0.68f
        );
        form.addChild(validationText);
        form.addChild(new UiButton(
                frame, 81, 151, 91, 23,
                Component.translatable("gui.guildengine.cancel"), cancelAction
        ));
        form.addChild(new UiButton(
                frame, 179, 151, 101, 23,
                Component.translatable("gui.guildengine.create.action"), this::submit
        ));

        form.addChild(new UiText(
                frame, 302, 12, 270, 12,
                Component.translatable("gui.guildengine.create.preset_field"),
                GuildEngineTheme.GOLD_MUTED, 0.76f
        ));
        addPresetButton(form, frame, OrganizationPreset.BLANK, 302, 27, 272, 27);
        addPresetButton(form, frame, OrganizationPreset.SECT, 302, 61, 132, 20);
        addPresetButton(form, frame, OrganizationPreset.COURT, 442, 61, 132, 20);
        addPresetButton(form, frame, OrganizationPreset.CONSORTIUM, 302, 87, 132, 20);
        addPresetButton(form, frame, OrganizationPreset.ORDER, 442, 87, 132, 20);

        selectedPresetText = new UiText(
                frame, 302, 116, 272, 11,
                Component.translatable(selectedPreset.nameTranslationKey()),
                GuildEngineTheme.GOLD, 0.76f
        );
        selectedPresetDescription = new UiText(
                frame, 302, 134, 272, 32,
                Component.translatable(selectedPreset.descriptionTranslationKey()),
                GuildEngineTheme.TEXT_MUTED, 0.66f
        );
        form.addChild(selectedPresetText);
        form.addChild(selectedPresetDescription);
        addChild(form);

        focus(Field.NAME);
    }

    private void addPresetButton(
            UiSurface form,
            UIFrame frame,
            OrganizationPreset preset,
            int x,
            int y,
            int width,
            int height
    ) {
        form.addChild(new UiButton(
                frame,
                x,
                y,
                width,
                height,
                Component.translatable(preset.nameTranslationKey()),
                () -> selectPreset(preset)
        ));
    }

    private void selectPreset(OrganizationPreset preset) {
        selectedPreset = preset;
        selectedPresetText.setText(Component.translatable(preset.nameTranslationKey()));
        selectedPresetDescription.setText(Component.translatable(preset.descriptionTranslationKey()));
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
        ClientPacketDistributor.sendToServer(
                DashboardActionPayload.createOrganization(name, motto, selectedPreset.id())
        );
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
