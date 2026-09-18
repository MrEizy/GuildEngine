package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.map.GuildMapLayer;
import net.zic.guildengine.client.ui.map.GuildMapRenderContext;
import net.zic.guildengine.network.payload.GuildMapOverlayPayload;

public final class GuildMapPlayerLayer implements GuildMapLayer {

    @Override
    public void render(GuiGraphicsExtractor graphics, GuildMapRenderContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        double blockX;
        double blockZ;
        float yaw;

        if (minecraft.player != null && minecraft.level != null
                && context.dimensionId().equals(minecraft.level.dimension().identifier().toString())) {
            blockX = minecraft.player.getX();
            blockZ = minecraft.player.getZ();
            yaw = minecraft.player.getYRot();
        } else {
            GuildMapOverlayPayload payload = context.overlay();
            if (payload == null || !context.dimensionId().equals(payload.playerDimensionId())) {
                return;
            }
            blockX = payload.playerBlockX() + 0.5D;
            blockZ = payload.playerBlockZ() + 0.5D;
            yaw = payload.playerYaw();
        }

        int x = context.blockScreenX(blockX);
        int y = context.blockScreenY(blockZ);
        if (x < -12 || y < -12 || x > context.width() + 12 || y > context.height() + 12) {
            return;
        }
        graphics.fill(x - 5, y - 5, x + 6, y + 6, 0xCC0B1118);
        graphics.fill(x - 1, y - 6, x + 2, y + 7, GuildEngineTheme.GOLD);
        graphics.fill(x - 6, y - 1, x + 7, y + 2, GuildEngineTheme.GOLD);
        graphics.fill(x - 2, y - 2, x + 3, y + 3, GuildEngineTheme.TEXT_PRIMARY);
        double radians = Math.toRadians(yaw);
        int tipX = x + (int) Math.round(-Math.sin(radians) * 7.0D);
        int tipY = y + (int) Math.round(Math.cos(radians) * 7.0D);
        graphics.fill(tipX - 1, tipY - 1, tipX + 2, tipY + 2, GuildEngineTheme.GOLD);
    }
}
