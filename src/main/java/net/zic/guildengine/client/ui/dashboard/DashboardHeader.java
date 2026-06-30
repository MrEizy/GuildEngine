package net.zic.guildengine.client.ui.dashboard;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.widgets.GEPanel;
import net.zic.guildengine.client.ui.widgets.GEText;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class DashboardHeader extends GEPanel {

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

        addChild(new GEText(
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
