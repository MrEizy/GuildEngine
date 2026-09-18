package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.map.GuildMapColors;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.map.GuildMapLayer;
import net.zic.guildengine.client.ui.map.GuildMapRenderContext;
import net.zic.guildengine.network.payload.GuildMapOverlayPayload;

public final class GuildMapGuildMemberLayer implements GuildMapLayer {

    @Override
    public void render(GuiGraphicsExtractor graphics, GuildMapRenderContext context) {
        GuildMapOverlayPayload payload = context.overlay();
        if (!context.showMembers() || payload == null) {
            return;
        }

        for (GuildMapOverlayPayload.MemberView member : payload.members()) {
            int x = context.blockScreenX(member.x() + 0.5D);
            int y = context.blockScreenY(member.z() + 0.5D);
            if (x < -24 || y < -24 || x > context.width() + 24 || y > context.height() + 24) {
                continue;
            }

            int color = GuildMapColors.opaque(member.color());
            graphics.fill(x - 4, y - 4, x + 5, y + 5, GuildEngineTheme.ROOT);
            graphics.fill(x - 2, y - 2, x + 3, y + 3, color);
            drawHeading(graphics, x, y, member.yaw(), color);

            if (context.camera().pixelsPerBlock() >= 0.7D && !member.displayName().isBlank()) {
                graphics.text(
                        Minecraft.getInstance().font,
                        Component.literal(member.displayName()).getVisualOrderText(),
                        x + 7,
                        y - 4,
                        GuildEngineTheme.TEXT_PRIMARY,
                        true
                );
            }
        }
    }

    private static void drawHeading(GuiGraphicsExtractor graphics, int x, int y, int yaw, int color) {
        double radians = Math.toRadians(yaw);
        int dx = (int) Math.round(-Math.sin(radians) * 5.0D);
        int dy = (int) Math.round(Math.cos(radians) * 5.0D);
        int tipX = x + dx;
        int tipY = y + dy;
        graphics.fill(tipX - 1, tipY - 1, tipX + 2, tipY + 2, color);
    }
}
