package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.EmblemDisplay;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiStepSlider;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.emblem.OrganizationEmblem;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.OrganizationPermission;

public final class EmblemBuilderPanel extends UiSurface {

    private final UIFrame frame;
    private final boolean editable;
    private final RenderableElement controlsHost;

    private OrganizationEmblem draft;
    private EmblemDisplay preview;
    private boolean placementMode;

    public EmblemBuilderPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            Runnable closeAction
    ) {
        super(frame, 8, 84, GuildEngineTheme.DASHBOARD_WIDTH - 16, 258,
                GuildEngineTheme.PANEL, GuildEngineTheme.BORDER);

        this.frame = frame;
        this.editable = payload.hasOrganization()
                && payload.featureEnabled(OrganizationDashboardPayload.FEATURE_EMBLEMS)
                && payload.viewerHasPermission(OrganizationPermission.EDIT_EMBLEM);
        this.controlsHost = new RenderableElement(frame, 0, 0);

        addChild(new UiText(frame, 18, 14, 330, 18,
                Component.translatable("gui.guildengine.emblem.title"), GuildEngineTheme.GOLD, 1.4f));

        if (!payload.featureEnabled(OrganizationDashboardPayload.FEATURE_EMBLEMS)) {
            addChild(new UiText(frame, 18, 54, 440, 14,
                    Component.translatable("gui.guildengine.emblem.disabled"),
                    GuildEngineTheme.TEXT_MUTED, 0.9f));
            return;
        }

        if (!payload.hasOrganization()) {
            addChild(new UiText(frame, 18, 54, 440, 14,
                    Component.translatable("gui.guildengine.emblem.join_to_edit"),
                    GuildEngineTheme.TEXT_MUTED, 0.9f));
            return;
        }

        this.draft = payload.emblem().toEmblem();

        addChild(new UiText(frame, 18, 39, 386, 12,
                Component.translatable(editable
                        ? "gui.guildengine.emblem.editable"
                        : "gui.guildengine.emblem.read_only"),
                GuildEngineTheme.TEXT_MUTED, 0.83f));

        UiSurface previewCard = new UiSurface(frame, 18, 62, 196, 173,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);
        previewCard.addChild(new UiText(frame, 12, 10, 170, 12,
                Component.translatable("gui.guildengine.emblem.preview"),
                GuildEngineTheme.GOLD_MUTED, 0.74f));
        preview = new EmblemDisplay(frame, 44, 28, 108, draft);
        previewCard.addChild(preview);
        previewCard.addChild(new UiText(frame, 12, 145, 170, 12,
                Component.literal(payload.organizationName()), GuildEngineTheme.TEXT_PRIMARY, 0.82f).centered());
        addChild(previewCard);

        UiButton design = new UiButton(frame, 425, 31, 86, 20,
                Component.translatable("gui.guildengine.emblem.design"), () -> {
            placementMode = false;
            rebuildControls();
        });
        UiButton placement = new UiButton(frame, 520, 31, 96, 20,
                Component.translatable("gui.guildengine.emblem.position"), () -> {
            placementMode = true;
            rebuildControls();
        });
        design.setDisabled(!editable);
        placement.setDisabled(!editable);
        addChild(design);
        addChild(placement);

        addChild(controlsHost);
        rebuildControls();

        addChild(new UiButton(frame, 443, 231, 76, 20,
                Component.translatable("gui.guildengine.close"), closeAction));

        UiButton save = new UiButton(frame, 528, 231, 88, 20,
                Component.translatable("gui.guildengine.save"), () ->
                ClientPacketDistributor.sendToServer(DashboardActionPayload.setEmblem(draft.toWire())));
        save.setDisabled(!editable);
        addChild(save);
    }

    private void rebuildControls() {
        controlsHost.removeChildren();
        if (placementMode) {
            buildPlacementControls();
        } else {
            buildDesignControls();
        }
    }

    private void buildDesignControls() {
        addChoiceRow(234, 58, "gui.guildengine.emblem.background", draft.background().translationKey(),
                () -> update(draft.withBackground(draft.background().previous())),
                () -> update(draft.withBackground(draft.background().next())));
        addChoiceRow(234, 101, "gui.guildengine.emblem.background_color", draft.backgroundColor().translationKey(),
                () -> update(draft.withBackgroundColor(draft.backgroundColor().previous())),
                () -> update(draft.withBackgroundColor(draft.backgroundColor().next())));
        addChoiceRow(234, 144, "gui.guildengine.emblem.primary_symbol", draft.primarySymbol().translationKey(),
                () -> update(draft.withPrimarySymbol(draft.primarySymbol().previous())),
                () -> update(draft.withPrimarySymbol(draft.primarySymbol().next())));
        addChoiceRow(234, 187, "gui.guildengine.emblem.primary_color", draft.primaryColor().translationKey(),
                () -> update(draft.withPrimaryColor(draft.primaryColor().previous())),
                () -> update(draft.withPrimaryColor(draft.primaryColor().next())));
        addChoiceRow(428, 58, "gui.guildengine.emblem.secondary_symbol", draft.secondarySymbol().translationKey(),
                () -> update(draft.withSecondarySymbol(draft.secondarySymbol().previous())),
                () -> update(draft.withSecondarySymbol(draft.secondarySymbol().next())));
        addChoiceRow(428, 101, "gui.guildengine.emblem.secondary_color", draft.secondaryColor().translationKey(),
                () -> update(draft.withSecondaryColor(draft.secondaryColor().previous())),
                () -> update(draft.withSecondaryColor(draft.secondaryColor().next())));
        addChoiceRow(428, 144, "gui.guildengine.emblem.border", draft.border().translationKey(),
                () -> update(draft.withBorder(draft.border().previous())),
                () -> update(draft.withBorder(draft.border().next())));
        addChoiceRow(428, 187, "gui.guildengine.emblem.border_color", draft.borderColor().translationKey(),
                () -> update(draft.withBorderColor(draft.borderColor().previous())),
                () -> update(draft.withBorderColor(draft.borderColor().next())));
    }

    private void buildPlacementControls() {
        controlsHost.addChild(new UiText(frame, 234, 61, 360, 11,
                Component.translatable("gui.guildengine.emblem.placement.description"),
                GuildEngineTheme.TEXT_MUTED, 0.74f));

        addSliderRow(234, 87, "gui.guildengine.emblem.primary_x", draft.primaryOffsetX(), value ->
                update(draft.withPrimaryOffsetX(value)));
        addSliderRow(428, 87, "gui.guildengine.emblem.primary_y", draft.primaryOffsetY(), value ->
                update(draft.withPrimaryOffsetY(value)));
        addSliderRow(234, 141, "gui.guildengine.emblem.secondary_x", draft.secondaryOffsetX(), value ->
                update(draft.withSecondaryOffsetX(value)));
        addSliderRow(428, 141, "gui.guildengine.emblem.secondary_y", draft.secondaryOffsetY(), value ->
                update(draft.withSecondaryOffsetY(value)));

        UiButton reset = new UiButton(frame, 234, 195, 110, 21,
                Component.translatable("gui.guildengine.emblem.reset_position"), () ->
                update(draft.resetOffsets()));
        reset.setDisabled(!editable);
        controlsHost.addChild(reset);
    }

    private void addChoiceRow(
            int x,
            int y,
            String labelKey,
            String valueKey,
            Runnable previous,
            Runnable next
    ) {
        controlsHost.addChild(new UiText(frame, x, y, 150, 10,
                Component.translatable(labelKey), GuildEngineTheme.TEXT_MUTED, 0.68f));
        controlsHost.addChild(new UiText(frame, x + 29, y + 16, 114, 11,
                Component.translatable(valueKey), GuildEngineTheme.TEXT_PRIMARY, 0.78f).centered());

        UiButton previousButton = new UiButton(frame, x, y + 12, 24, 20,
                Component.translatable("gui.guildengine.control.left"), previous);
        UiButton nextButton = new UiButton(frame, x + 148, y + 12, 24, 20,
                Component.translatable("gui.guildengine.control.right"), next);
        previousButton.setDisabled(!editable);
        nextButton.setDisabled(!editable);
        controlsHost.addChild(previousButton);
        controlsHost.addChild(nextButton);
    }

    private void addSliderRow(
            int x,
            int y,
            String labelKey,
            int value,
            java.util.function.IntConsumer changed
    ) {
        controlsHost.addChild(new UiText(frame, x, y, 162, 10,
                Component.translatable("gui.guildengine.emblem.offset_value",
                        Component.translatable(labelKey), signed(value)),
                GuildEngineTheme.TEXT_MUTED, 0.68f));
        UiStepSlider slider = new UiStepSlider(
                frame, x, y + 14, 170, value,
                OrganizationEmblem.MIN_SYMBOL_OFFSET,
                OrganizationEmblem.MAX_SYMBOL_OFFSET,
                OrganizationEmblem.SYMBOL_OFFSET_STEP,
                changed
        );
        slider.setActive(editable);
        controlsHost.addChild(slider);
    }

    private void update(OrganizationEmblem updated) {
        draft = updated;
        preview.setEmblem(draft);
        rebuildControls();
    }

    private static String signed(int value) {
        return value > 0 ? "+" + value : Integer.toString(value);
    }
}
