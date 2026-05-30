package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.DashboardInputHandler;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.EmblemDisplay;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.client.ui.element.UiTextInput;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.emblem.OrganizationEmblem;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.preset.OrganizationPreset;

import java.util.function.Consumer;

public final class CreateOrganizationPanel extends UiSurface implements DashboardInputHandler {

    private final UiTextInput nameInput;
    private final UiTextInput mottoInput;
    private final UiText selectedPresetText;
    private final UiText selectedPresetDescription;
    private UiTextInput activeInput;
    private final UiText validationText;
    private final OrganizationEmblem selectedEmblem;
    private OrganizationPreset selectedPreset;
    private final Consumer<Draft> draftChanged;

    public CreateOrganizationPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            OrganizationEmblem selectedEmblem,
            String initialName,
            String initialMotto,
            String initialPresetId,
            Runnable editEmblemAction,
            Consumer<Draft> draftChanged,
            Runnable cancelAction
    ) {
        super(
                frame, 8, 84,
                GuildEngineTheme.DASHBOARD_WIDTH - 16, 258,
                GuildEngineTheme.PANEL, GuildEngineTheme.BORDER
        );

        selectedPreset = OrganizationPreset.fromId(initialPresetId);
        this.selectedEmblem = selectedEmblem == null ? OrganizationEmblem.defaultEmblem() : selectedEmblem;
        this.draftChanged = draftChanged;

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
                frame, 16, 27, 224, 25,
                Component.translatable("gui.guildengine.create.name_placeholder"),
                initialName == null ? "" : initialName, 32, ignored -> submit(), () -> focus(Field.NAME)
        );
        form.addChild(nameInput);

        form.addChild(new UiText(
                frame, 16, 59, 250, 12,
                Component.translatable("gui.guildengine.create.motto_field"),
                GuildEngineTheme.GOLD_MUTED, 0.76f
        ));
        mottoInput = new UiTextInput(
                frame, 16, 74, 224, 25,
                Component.translatable("gui.guildengine.create.motto_placeholder"),
                initialMotto == null ? "" : initialMotto, 64, ignored -> submit(), () -> focus(Field.MOTTO)
        );
        form.addChild(mottoInput);

        UiSurface emblemCard = new UiSurface(
                frame, 247, 27, 34, 72,
                GuildEngineTheme.PANEL, GuildEngineTheme.BORDER
        );
        emblemCard.addChild(new EmblemDisplay(frame, 4, 5, 26, this.selectedEmblem));
        form.addChild(emblemCard);
        form.addChild(new UiButton(
                frame, 247, 105, 34, 20,
                Component.translatable("gui.guildengine.create.emblem_button"), () -> {
                    rememberDraft();
                    editEmblemAction.run();
                }
        ));

        validationText = new UiText(
                frame, 16, 108, 224, 24,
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
        rememberDraft();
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
                DashboardActionPayload.createOrganization(name, motto, selectedPreset.id(), selectedEmblem.toWire())
        );
    }

    private void rememberDraft() {
        if (draftChanged != null) {
            draftChanged.accept(new Draft(nameInput.value(), mottoInput.value(), selectedPreset.id()));
        }
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return activeInput != null && activeInput.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return activeInput != null && activeInput.keyPressed(event);
    }

    public record Draft(String name, String motto, String presetId) {
    }

    private enum Field {
        NAME,
        MOTTO
    }
}
