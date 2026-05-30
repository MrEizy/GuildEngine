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

public final class ChatPanel extends UiSurface implements DashboardInputHandler {

    private static final int MAX_MESSAGE_LENGTH = 120;

    private final UiTextInput messageInput;
    private final UiText validationText;

    public ChatPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload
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

        addChild(new UiText(
                frame,
                18,
                16,
                300,
                18,
                Component.translatable("gui.guildengine.chat.title", payload.singularName()),
                GuildEngineTheme.GOLD,
                1.4f
        ));

        if (!payload.featureEnabled(OrganizationDashboardPayload.FEATURE_CHAT)) {
            addChild(new UiText(
                    frame,
                    18,
                    50,
                    470,
                    14,
                    Component.translatable("gui.guildengine.chat.disabled"),
                    GuildEngineTheme.TEXT_MUTED,
                    0.9f
            ));
            messageInput = null;
            validationText = null;
            return;
        }

        if (!payload.hasOrganization()) {
            addChild(new UiText(
                    frame,
                    18,
                    50,
                    470,
                    14,
                    Component.translatable("gui.guildengine.chat.no_organization", payload.singularName()),
                    GuildEngineTheme.TEXT_MUTED,
                    0.9f
            ));
            messageInput = null;
            validationText = null;
            return;
        }

        addChild(new UiText(
                frame,
                18,
                40,
                286,
                12,
                Component.translatable("gui.guildengine.chat.description", payload.organizationName()),
                GuildEngineTheme.TEXT_MUTED,
                0.82f
        ));

        ScrollableChatMessageList messageList = new ScrollableChatMessageList(
                frame,
                18,
                61,
                598,
                137,
                payload.chatMessages(),
                payload.viewerHasPermission(OrganizationPermission.MANAGE_CHAT)
        );

        addChild(messageList);

        addChild(new UiButton(
                frame,
                296,
                35,
                69,
                21,
                Component.translatable("gui.guildengine.chat.messages"),
                messageList::showAllMessages
        ));

        addChild(new UiButton(
                frame,
                372,
                35,
                64,
                21,
                Component.translatable("gui.guildengine.chat.pins"),
                messageList::showPinnedMessages
        ));

        addChild(new UiButton(
                frame,
                449,
                35,
                78,
                21,
                Component.translatable("gui.guildengine.chat.older"),
                messageList::scrollOlder
        ));

        addChild(new UiButton(
                frame,
                537,
                35,
                79,
                21,
                Component.translatable("gui.guildengine.chat.latest"),
                messageList::scrollToLatest
        ));

        validationText = new UiText(
                frame,
                18,
                204,
                420,
                11,
                Component.translatable("gui.guildengine.chat.scroll_hint"),
                GuildEngineTheme.TEXT_MUTED,
                0.72f
        );
        addChild(validationText);

        messageInput = new UiTextInput(
                frame,
                18,
                221,
                489,
                27,
                Component.translatable("gui.guildengine.chat.placeholder"),
                "",
                MAX_MESSAGE_LENGTH,
                this::submit
        );
        messageInput.setSelected(true);
        addChild(messageInput);

        addChild(new UiButton(
                frame,
                517,
                221,
                99,
                27,
                Component.translatable("gui.guildengine.chat.send"),
                () -> submit(messageInput.value())
        ));
    }

    private void submit(String requestedMessage) {
        if (messageInput == null) {
            return;
        }

        String message = requestedMessage.strip();

        if (message.isBlank()) {
            validationText.setText(Component.translatable("gui.guildengine.chat.empty_message"));
            validationText.setTextColor(GuildEngineTheme.DANGER);
            return;
        }

        ClientPacketDistributor.sendToServer(
                DashboardActionPayload.sendChatMessage(message)
        );
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return messageInput != null && messageInput.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return messageInput != null && messageInput.keyPressed(event);
    }
}
