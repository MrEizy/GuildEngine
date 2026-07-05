package net.zic.guildengine.client.ui.dashboard;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.widgets.EmblemDisplay;
import net.zic.guildengine.client.ui.widgets.GEButton;
import net.zic.guildengine.client.ui.widgets.GEStepSlider;
import net.zic.guildengine.client.ui.widgets.GEText;
import net.zic.guildengine.features.emblem.EmblemLayer;
import net.zic.guildengine.features.emblem.OrganizationEmblem;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.OrganizationPermission;

import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

import net.zic.guildengine.client.ui.widgets.GEPanel;

public final class EmblemBuilderPanel extends DashboardPanel {

    private final UIFrame frame;
    private final boolean editable;
    private final RenderableElement controlsHost;

    private OrganizationEmblem draft;
    private EmblemDisplay preview;
    private boolean layersMode;
    private int selectedLayerIndex;

    public EmblemBuilderPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            Runnable closeAction
    ) {
        this(
                frame,
                payload,
                payload.emblem().toEmblem(),
                payload.organizationName(),
                payload.hasOrganization()
                        && payload.featureEnabled(OrganizationDashboardPayload.FEATURE_EMBLEMS)
                        && payload.viewerHasPermission(OrganizationPermission.EDIT_EMBLEM),
                closeAction,
                emblem -> ClientPacketDistributor.sendToServer(DashboardActionPayload.setEmblem(emblem.toWire()))
        );
    }

    public EmblemBuilderPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            OrganizationEmblem initialEmblem,
            String previewName,
            Runnable closeAction,
            Consumer<OrganizationEmblem> saveAction
    ) {
        this(
                frame,
                payload,
                initialEmblem,
                previewName,
                payload.featureEnabled(OrganizationDashboardPayload.FEATURE_EMBLEMS),
                closeAction,
                saveAction
        );
    }

    private EmblemBuilderPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            OrganizationEmblem initialEmblem,
            String previewName,
            boolean editable,
            Runnable closeAction,
            Consumer<OrganizationEmblem> saveAction
    ) {
        super(frame);

        this.frame = frame;
        this.editable = editable;
        this.controlsHost = new RenderableElement(frame, 0, 0);

        addChild(new GEText(frame, 18, 14, 330, 18,
                Component.translatable("gui.guildengine.emblem.title"), GuildEngineTheme.GOLD, 1.4f));

        if (!payload.featureEnabled(OrganizationDashboardPayload.FEATURE_EMBLEMS)) {
            addChild(new GEText(frame, 18, 54, 440, 14,
                    Component.translatable("gui.guildengine.emblem.disabled"),
                    GuildEngineTheme.TEXT_MUTED, 0.9f));
            return;
        }

        this.draft = initialEmblem == null ? OrganizationEmblem.defaultEmblem() : initialEmblem;
        this.selectedLayerIndex = Math.max(0, draft.layers().size() - 1);

        addChild(new GEText(frame, 18, 39, 386, 12,
                Component.translatable(editable
                        ? "gui.guildengine.emblem.editable"
                        : "gui.guildengine.emblem.read_only"),
                GuildEngineTheme.TEXT_MUTED, 0.83f));

        GEPanel previewCard = new GEPanel(frame, 18, 62, 196, 173,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);
        previewCard.addChild(new GEText(frame, 12, 10, 170, 12,
                Component.translatable("gui.guildengine.emblem.preview"),
                GuildEngineTheme.GOLD_MUTED, 0.74f));
        preview = new EmblemDisplay(frame, 44, 28, 108, draft);
        previewCard.addChild(preview);
        previewCard.addChild(new GEText(frame, 12, 145, 170, 12,
                previewName == null || previewName.isBlank() ? Component.translatable("gui.guildengine.create.emblem_preview") : Component.literal(previewName), GuildEngineTheme.TEXT_PRIMARY, 0.82f).centered());
        addChild(previewCard);

        GEButton design = new GEButton(frame, 425, 31, 86, 20,
                Component.translatable("gui.guildengine.emblem.design"), () -> {
            layersMode = false;
            rebuildControls();
        });
        GEButton layers = new GEButton(frame, 520, 31, 96, 20,
                Component.translatable("gui.guildengine.emblem.layers"), () -> {
            layersMode = true;
            rebuildControls();
        });
        design.setDisabled(!editable);
        layers.setDisabled(!editable);
        addChild(design);
        addChild(layers);

        addChild(controlsHost);
        rebuildControls();

        addChild(new GEButton(frame, 443, 231, 76, 20,
                Component.translatable("gui.guildengine.close"), closeAction));

        GEButton save = new GEButton(frame, 528, 231, 88, 20,
                Component.translatable("gui.guildengine.save"), () -> saveAction.accept(draft));
        save.setDisabled(!editable);
        addChild(save);
    }

    private void rebuildControls() {
        controlsHost.removeChildren();

        if (layersMode) {
            buildLayerControls();
        } else {
            buildDesignControls();
        }
    }

    private void buildDesignControls() {
        controlsHost.addChild(new GEText(frame, 234, 59, 370, 11,
                Component.translatable("gui.guildengine.emblem.design.description"),
                GuildEngineTheme.TEXT_MUTED, 0.74f));
        addChoiceRow(234, 87, "gui.guildengine.emblem.background",
                Component.translatable(draft.background().translationKey()),
                () -> update(draft.withBackground(draft.background().previous())),
                () -> update(draft.withBackground(draft.background().next())));
        addChoiceRow(428, 87, "gui.guildengine.emblem.background_color",
                Component.translatable(draft.backgroundColor().translationKey()),
                () -> update(draft.withBackgroundColor(draft.backgroundColor().previous())),
                () -> update(draft.withBackgroundColor(draft.backgroundColor().next())));
        addChoiceRow(234, 144, "gui.guildengine.emblem.border",
                Component.translatable(draft.border().translationKey()),
                () -> update(draft.withBorder(draft.border().previous())),
                () -> update(draft.withBorder(draft.border().next())));
        addChoiceRow(428, 144, "gui.guildengine.emblem.border_color",
                Component.translatable(draft.borderColor().translationKey()),
                () -> update(draft.withBorderColor(draft.borderColor().previous())),
                () -> update(draft.withBorderColor(draft.borderColor().next())));
    }

    private void buildLayerControls() {
        EmblemLayer layer = draft.layer(selectedLayerIndex);

        addChoiceRow(234, 58, "gui.guildengine.emblem.layer",
                Component.translatable(
                        "gui.guildengine.emblem.layer_value",
                        selectedLayerIndex + 1,
                        draft.layers().size()
                ),
                () -> selectLayer(-1),
                () -> selectLayer(1));

        GEButton add = new GEButton(frame, 428, 70, 86, 20,
                Component.translatable("gui.guildengine.emblem.add_layer"), this::addLayer);
        GEButton remove = new GEButton(frame, 522, 70, 94, 20,
                Component.translatable("gui.guildengine.emblem.remove_layer"), this::removeLayer);
        add.setDisabled(!editable || draft.layers().size() >= OrganizationEmblem.MAX_LAYERS);
        remove.setDisabled(!editable);
        controlsHost.addChild(add);
        controlsHost.addChild(remove);

        addChoiceRow(234, 100, "gui.guildengine.emblem.symbol",
                Component.translatable(layer.symbol().translationKey()),
                () -> update(draft.withLayerSymbol(selectedLayerIndex, layer.symbol().previous())),
                () -> update(draft.withLayerSymbol(selectedLayerIndex, layer.symbol().next())));
        addChoiceRow(428, 100, "gui.guildengine.emblem.symbol_color",
                Component.translatable(layer.color().translationKey()),
                () -> update(draft.withLayerColor(selectedLayerIndex, layer.color().previous())),
                () -> update(draft.withLayerColor(selectedLayerIndex, layer.color().next())));

        addSliderRow(234, 143, "gui.guildengine.emblem.layer_x",
                layer.offsetX(), EmblemLayer.MIN_OFFSET, EmblemLayer.MAX_OFFSET, EmblemLayer.OFFSET_STEP,
                EmblemBuilderPanel::signed,
                value -> updateLive(draft.withLayerOffsetX(selectedLayerIndex, value)));

        addSliderRow(428, 143, "gui.guildengine.emblem.layer_y",
                layer.offsetY(), EmblemLayer.MIN_OFFSET, EmblemLayer.MAX_OFFSET, EmblemLayer.OFFSET_STEP,
                EmblemBuilderPanel::signed,
                value -> updateLive(draft.withLayerOffsetY(selectedLayerIndex, value)));

        addSliderRow(234, 185, "gui.guildengine.emblem.layer_scale",
                layer.scale(), EmblemLayer.MIN_SCALE, EmblemLayer.MAX_SCALE, EmblemLayer.SCALE_STEP,
                value -> value + "%",
                value -> updateLive(draft.withLayerScale(selectedLayerIndex, value)));

        GEButton lower = new GEButton(frame, 428, 196, 55, 20,
                Component.translatable("gui.guildengine.emblem.lower_layer"), this::lowerLayer);
        GEButton raise = new GEButton(frame, 489, 196, 55, 20,
                Component.translatable("gui.guildengine.emblem.raise_layer"), this::raiseLayer);
        GEButton reset = new GEButton(frame, 550, 196, 66, 20,
                Component.translatable("gui.guildengine.emblem.reset_layer"), () ->
                update(draft.resetLayerPlacement(selectedLayerIndex)));
        lower.setDisabled(!editable || selectedLayerIndex == 0);
        raise.setDisabled(!editable || selectedLayerIndex >= draft.layers().size() - 1);
        reset.setDisabled(!editable);
        controlsHost.addChild(lower);
        controlsHost.addChild(raise);
        controlsHost.addChild(reset);
    }

    private void selectLayer(int direction) {
        int count = draft.layers().size();
        selectedLayerIndex = (selectedLayerIndex + direction + count) % count;
        rebuildControls();
    }

    private void addLayer() {
        if (!editable || draft.layers().size() >= OrganizationEmblem.MAX_LAYERS) {
            return;
        }

        draft = draft.addLayer();
        selectedLayerIndex = draft.layers().size() - 1;
        preview.setEmblem(draft);
        rebuildControls();
    }

    private void removeLayer() {
        if (!editable) {
            return;
        }

        draft = draft.removeLayer(selectedLayerIndex);
        selectedLayerIndex = Math.min(selectedLayerIndex, draft.layers().size() - 1);
        preview.setEmblem(draft);
        rebuildControls();
    }

    private void lowerLayer() {
        if (!editable || selectedLayerIndex <= 0) {
            return;
        }

        draft = draft.lowerLayer(selectedLayerIndex);
        selectedLayerIndex--;
        preview.setEmblem(draft);
        rebuildControls();
    }

    private void raiseLayer() {
        if (!editable || selectedLayerIndex >= draft.layers().size() - 1) {
            return;
        }

        draft = draft.raiseLayer(selectedLayerIndex);
        selectedLayerIndex++;
        preview.setEmblem(draft);
        rebuildControls();
    }

    private void addChoiceRow(
            int x,
            int y,
            String labelKey,
            Component value,
            Runnable previous,
            Runnable next
    ) {
        controlsHost.addChild(new GEText(frame, x, y, 150, 10,
                Component.translatable(labelKey), GuildEngineTheme.TEXT_MUTED, 0.68f));
        controlsHost.addChild(new GEText(frame, x + 29, y + 16, 114, 11,
                value, GuildEngineTheme.TEXT_PRIMARY, 0.78f).centered());

        GEButton previousButton = new GEButton(frame, x, y + 12, 24, 20,
                Component.translatable("gui.guildengine.control.left"), previous);
        GEButton nextButton = new GEButton(frame, x + 148, y + 12, 24, 20,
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
            int minimum,
            int maximum,
            int step,
            IntFunction<String> displayValue,
            IntConsumer changed
    ) {
        GEText label = new GEText(frame, x, y, 162, 10,
                Component.translatable("gui.guildengine.emblem.value",
                        Component.translatable(labelKey),
                        displayValue.apply(value)),
                GuildEngineTheme.TEXT_MUTED, 0.68f);

        controlsHost.addChild(label);

        GEStepSlider slider = new GEStepSlider(
                frame,
                x,
                y + 12,
                170,
                value,
                minimum,
                maximum,
                step,
                next -> {
                    changed.accept(next);
                    label.setText(Component.translatable(
                            "gui.guildengine.emblem.value",
                            Component.translatable(labelKey),
                            displayValue.apply(next)
                    ));
                }
        );

        slider.setActive(editable);
        controlsHost.addChild(slider);
    }


    private void update(OrganizationEmblem updated) {
        draft = updated;
        selectedLayerIndex = Math.max(0, Math.min(selectedLayerIndex, draft.layers().size() - 1));
        preview.setEmblem(draft);
        rebuildControls();
    }

    private void updateLive(OrganizationEmblem updated) {
        draft = updated;
        selectedLayerIndex = Math.max(0, Math.min(selectedLayerIndex, draft.layers().size() - 1));
        preview.setEmblem(draft);
    }

    private static String signed(int value) {
        return value > 0 ? "+" + value : Integer.toString(value);
    }
}
