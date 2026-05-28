package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.List;


public final class MemberRoleDropdown extends UiSurface {

    private static final int VISIBLE_OPTIONS = 5;

    private final UIFrame frame;
    private final String playerId;
    private final String currentRoleId;
    private final List<OrganizationDashboardPayload.RoleView> options;
    private final Runnable closeAction;

    private final RenderableElement optionsHost;
    private final UiText rangeText;

    private int scrollOffset;

    public MemberRoleDropdown(
            UIFrame frame,
            int x,
            int y,
            String playerName,
            String playerId,
            String currentRoleId,
            List<OrganizationDashboardPayload.RoleView> options,
            Runnable closeAction
    ) {
        super(
                frame,
                x,
                y,
                196,
                159,
                GuildEngineTheme.PANEL_RAISED,
                GuildEngineTheme.BORDER_BRIGHT
        );

        this.frame = frame;
        this.playerId = playerId;
        this.currentRoleId = currentRoleId;
        this.options = List.copyOf(options);
        this.closeAction = closeAction;

        addChild(new UiText(
                frame,
                9,
                8,
                127,
                10,
                Component.translatable("gui.guildengine.members.role_for", playerName),
                GuildEngineTheme.GOLD_MUTED,
                0.69f
        ));

        addChild(new UiButton(
                frame,
                164,
                4,
                25,
                18,
                Component.translatable("gui.guildengine.close.symbol"),
                closeAction
        ));

        optionsHost = new RenderableElement(frame, 0, 0);
        rangeText = new UiText(
                frame,
                8,
                142,
                85,
                10,
                "",
                GuildEngineTheme.TEXT_MUTED,
                0.65f
        );

        addChild(optionsHost);
        addChild(rangeText);
        addChild(new UiButton(frame, 126, 136, 28, 18, Component.translatable("gui.guildengine.control.up"), this::scrollUp));
        addChild(new UiButton(frame, 159, 136, 28, 18, Component.translatable("gui.guildengine.control.down"), this::scrollDown));

        addEventListener(EasyEvents.GLOBAL_MOUSE_SCROLL_EVENT, this::onMouseScrolled);

        ensureCurrentVisible();
        rebuildOptions();
    }

    private void onMouseScrolled(EasyEvent event) {
        if (!(event instanceof EasyMouseEvent mouseEvent)) {
            return;
        }

        if (!isPointBounded(mouseEvent.getMouseX(), mouseEvent.getMouseY())) {
            return;
        }

        if (mouseEvent.getScrollY() > 0.0D) {
            scrollUp();
        } else if (mouseEvent.getScrollY() < 0.0D) {
            scrollDown();
        }
    }

    private void scrollUp() {
        if (scrollOffset > 0) {
            scrollOffset--;
            rebuildOptions();
        }
    }

    private void scrollDown() {
        if (scrollOffset < maximumScrollOffset()) {
            scrollOffset++;
            rebuildOptions();
        }
    }

    private void ensureCurrentVisible() {
        for (int index = 0; index < options.size(); index++) {
            if (options.get(index).roleId().equals(currentRoleId)) {
                scrollOffset = Math.max(0, index - VISIBLE_OPTIONS + 1);
                return;
            }
        }
    }

    private void rebuildOptions() {
        optionsHost.removeChildren();

        int endExclusive = Math.min(options.size(), scrollOffset + VISIBLE_OPTIONS);
        int y = 26;

        for (int index = scrollOffset; index < endExclusive; index++) {
            OrganizationDashboardPayload.RoleView role = options.get(index);
            boolean current = role.roleId().equals(currentRoleId);

            UiButton option = new UiButton(
                    frame,
                    8,
                    y,
                    180,
                    20,
                    current ? Component.translatable("gui.guildengine.members.role.current", role.displayComponent()) : role.displayComponent(),
                    current
                            ? null
                            : () -> {
                                closeAction.run();
                                ClientPacketDistributor.sendToServer(
                                        DashboardActionPayload.setMemberRole(
                                                playerId,
                                                role.roleId()
                                        )
                                );
                            }
            );

            option.setDisabled(current);
            optionsHost.addChild(option);
            y += 21;
        }

        if (options.isEmpty()) {
            rangeText.setText(Component.translatable("gui.guildengine.members.no_assignable_roles"));
            return;
        }

        rangeText.setText(Component.translatable("gui.guildengine.pagination", scrollOffset + 1, endExclusive, options.size()));
    }

    private int maximumScrollOffset() {
        return Math.max(0, options.size() - VISIBLE_OPTIONS);
    }
}
