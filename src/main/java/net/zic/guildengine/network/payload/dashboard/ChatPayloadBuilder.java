package net.zic.guildengine.network.payload.dashboard;

import net.zic.guildengine.config.Config;
import net.zic.guildengine.features.chat.OrganizationChatService;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.ChatMessageView;

public final class ChatPayloadBuilder implements DashboardPayloadBuilder {
    @Override
    public void build(DashboardPayloadContext context, DashboardPayloadDraft draft) {
        if (context.organization().isEmpty()
                || !Config.ENABLE_CHAT.get()
                || !context.includeForPanel(DashboardPanelId.includesChat(context.panelId()))) {
            return;
        }

        var organization = context.organization().get();
        draft.chatMessages = OrganizationChatService.get(context.server())
                .history(organization.id())
                .stream()
                .map(message -> new ChatMessageView(
                        message.id().toString(),
                        message.senderId().toString(),
                        message.senderName(),
                        message.senderRoleId(),
                        DashboardPayloadViews.resolveChatRoleName(organization, message),
                        message.message(),
                        message.sentAtMillis(),
                        message.pinned()
                ))
                .toList();
    }
}
