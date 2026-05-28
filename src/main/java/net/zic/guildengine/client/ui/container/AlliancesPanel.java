package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.AllianceSection;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.OrganizationPermission;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

public final class AlliancesPanel extends UiSurface {

    private final UIFrame frame;
    private final OrganizationDashboardPayload payload;
    private final Consumer<AllianceSection> selectedSectionChanged;
    private final RenderableElement listHost;
    private final Map<AllianceSection, SectionButton> buttons =
            new EnumMap<>(AllianceSection.class);

    private AllianceSection section;

    public AlliancesPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            AllianceSection initialSection,
            Consumer<AllianceSection> selectedSectionChanged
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

        this.frame = frame;
        this.payload = payload;
        this.selectedSectionChanged = selectedSectionChanged;
        this.listHost = new RenderableElement(frame, 0, 0);

        addChild(new UiText(
                frame,
                18,
                16,
                300,
                18,
                Component.translatable("gui.guildengine.alliances.title"),
                GuildEngineTheme.GOLD,
                1.4f
        ));

        if (!payload.featureEnabled(OrganizationDashboardPayload.FEATURE_ALLIANCES)) {
            addChild(new UiText(
                    frame,
                    18,
                    51,
                    440,
                    14,
                    Component.translatable("gui.guildengine.alliances.disabled"),
                    GuildEngineTheme.TEXT_MUTED,
                    0.9f
            ));
            return;
        }

        if (!payload.hasOrganization()) {
            addChild(new UiText(
                    frame,
                    18,
                    51,
                    440,
                    14,
                    Component.translatable("gui.guildengine.alliances.no_organization", payload.singularName()),
                    GuildEngineTheme.TEXT_MUTED,
                    0.9f
            ));
            return;
        }

        addChild(new UiText(
                frame,
                18,
                39,
                380,
                12,
                Component.translatable("gui.guildengine.alliances.description"),
                GuildEngineTheme.TEXT_MUTED,
                0.84f
        ));

        boolean canManage =
                payload.viewerHasPermission(OrganizationPermission.MANAGE_ALLIANCES);

        int x = 18;
        x = addSectionButton(frame, x, 115, Component.translatable("gui.guildengine.alliances.allies", payload.alliances().size()), AllianceSection.ALLIES);
        x = addSectionButton(frame, x, 126, Component.translatable("gui.guildengine.alliances.incoming", payload.incomingAllianceRequests().size()), AllianceSection.INCOMING);
        x = addSectionButton(frame, x, 126, Component.translatable("gui.guildengine.alliances.outgoing", payload.outgoingAllianceRequests().size()), AllianceSection.OUTGOING);
        addSectionButton(frame, x, 119, Component.translatable("gui.guildengine.alliances.find"), AllianceSection.DISCOVER);

        buttons.get(AllianceSection.INCOMING).setDisabled(!canManage);
        buttons.get(AllianceSection.OUTGOING).setDisabled(!canManage);
        buttons.get(AllianceSection.DISCOVER).setDisabled(!canManage);

        addChild(listHost);

        AllianceSection startingSection = initialSection == null
                ? AllianceSection.ALLIES
                : initialSection;

        if (!canManage && startingSection != AllianceSection.ALLIES) {
            startingSection = AllianceSection.ALLIES;
        }

        openSection(startingSection);
    }

    private int addSectionButton(
            UIFrame frame,
            int x,
            int width,
            Component label,
            AllianceSection section
    ) {
        SectionButton button = new SectionButton(
                frame,
                x,
                58,
                width,
                24,
                label,
                () -> openSection(section)
        );

        buttons.put(section, button);
        addChild(button);
        return x + width + 4;
    }

    private void openSection(AllianceSection newSection) {
        if (buttons.get(newSection).isDisabled()) {
            return;
        }

        section = newSection;
        selectedSectionChanged.accept(newSection);

        for (Map.Entry<AllianceSection, SectionButton> entry : buttons.entrySet()) {
            entry.getValue().setSelected(entry.getKey() == newSection);
        }

        listHost.removeChildren();
        listHost.addChild(new ScrollableAllianceList(
                frame,
                18,
                91,
                598,
                145,
                newSection,
                payload,
                payload.viewerHasPermission(OrganizationPermission.MANAGE_ALLIANCES)
        ));
    }

    private static final class SectionButton extends UiButton {

        private boolean selected;

        private SectionButton(
                UIFrame frame,
                int x,
                int y,
                int width,
                int height,
                Component label,
                Runnable action
        ) {
            super(frame, x, y, width, height, label, action);
        }

        @Override
        protected int getBackgroundColor() {
            return selected ? GuildEngineTheme.PANEL_HOVERED : super.getBackgroundColor();
        }

        @Override
        protected int getBorderColor() {
            return selected ? GuildEngineTheme.GOLD_DARK : super.getBorderColor();
        }

        @Override
        protected int getTextColor() {
            return selected ? GuildEngineTheme.GOLD : super.getTextColor();
        }

        private void setSelected(boolean selected) {
            this.selected = selected;
        }
    }
}
