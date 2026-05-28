package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class DashboardHeader extends UiSurface {

    public DashboardHeader(
            UIFrame frame,
            OrganizationDashboardPayload payload
    ) {
        super(
                frame,
                8,
                7,
                GuildEngineTheme.DASHBOARD_WIDTH - 16,
                24,
                GuildEngineTheme.ROOT,
                0x00000000
        );

        addChild(new UiText(
                frame,
                5,
                5,
                180,
                14,
                Component.translatable("gui.guildengine.header.title"),
                GuildEngineTheme.GOLD,
                1.15f
        ));
    }
}
