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
import net.zic.guildengine.organization.OrganizationRoleText;
import net.zic.guildengine.client.ui.widgets.GEPanel;

public final class RenameLeaderTitlePanel extends DashboardPanel implements DashboardInputHandler {

    private final GETextField titleInput;
    private final GEText validationText;

    public RenameLeaderTitlePanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            Runnable cancelAction
    ) {
        super(frame);

        addChild(new GEText(
                frame, 22, 18, 420, 18,
                Component.translatable("gui.guildengine.title_editor.title"),
                GuildEngineTheme.GOLD, 1.45f
        ));

        if (!payload.hasOrganization() || !payload.viewerIsOwner()) {
            addChild(new GEText(
                    frame, 22, 56, 510, 14,
                    Component.translatable("gui.guildengine.title_editor.owner_only"),
                    GuildEngineTheme.TEXT_MUTED, 0.9f
            ));
            titleInput = null;
            validationText = null;
            return;
        }

        addChild(new GEText(
                frame, 22, 45, 540, 12,
                Component.translatable("gui.guildengine.title_editor.description"),
                GuildEngineTheme.TEXT_MUTED, 0.86f
        ));

        GEPanel form = new GEPanel(
                frame, 105, 82, 425, 130,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER
        );

        form.addChild(new GEText(
                frame, 17, 16, 320, 12,
                Component.translatable("gui.guildengine.title_editor.field"),
                GuildEngineTheme.GOLD_MUTED, 0.78f
        ));

        titleInput = new GETextField(
                frame, 17, 36, 391, 29,
                Component.translatable("gui.guildengine.title_editor.placeholder"),
                OrganizationRoleText.editableValue(payload.leaderTitle()),
                32,
                this::submit
        );
        titleInput.setSelected(true);
        form.addChild(titleInput);

        validationText = new GEText(
                frame, 18, 73, 373, 12,
                Component.translatable("gui.guildengine.title_editor.hint"),
                GuildEngineTheme.TEXT_MUTED, 0.76f
        );
        form.addChild(validationText);

        form.addChild(new GEButton(
                frame, 209, 98, 88, 23,
                Component.translatable("gui.guildengine.cancel"),
                cancelAction
        ));

        form.addChild(new GEButton(
                frame, 303, 98, 105, 23,
                Component.translatable("gui.guildengine.save"),
                () -> submit(titleInput.value())
        ));

        addChild(form);
    }

    private void submit(String requestedTitle) {
        String title = requestedTitle.strip();

        if (title.length() < 2 || title.length() > 32) {
            validationText.setText(Component.translatable("gui.guildengine.title_editor.invalid"));
            validationText.setTextColor(GuildEngineTheme.DANGER);
            return;
        }

        validationText.setText(Component.translatable("gui.guildengine.title_editor.saving"));
        validationText.setTextColor(GuildEngineTheme.JADE);

        ClientPacketDistributor.sendToServer(
                DashboardActionPayload.setLeaderTitle(title)
        );
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return titleInput != null && titleInput.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return titleInput != null && titleInput.keyPressed(event);
    }
}
