package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.map.TerritoryMapLayer;
import net.zic.guildengine.client.ui.map.TerritoryMapRenderContext;
import net.zic.guildengine.client.ui.map.TerritoryMapViewport;

public final class PlayerMapLayer implements TerritoryMapLayer {

    private static final int EDGE_PADDING = 7;

    @Override
    public int priority() {
        return 700;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, TerritoryMapRenderContext context) {
        if (!context.payload().territoryMapDimensionId()
                .equals(context.payload().territoryMapPlayerDimensionId())) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        double blockX = minecraft.player == null
                ? context.payload().territoryMapPlayerBlockX() + 0.5D
                : minecraft.player.getX();
        double blockZ = minecraft.player == null
                ? context.payload().territoryMapPlayerBlockZ() + 0.5D
                : minecraft.player.getZ();
        float yaw = minecraft.player == null
                ? context.payload().territoryMapPlayerYaw()
                : minecraft.player.getYRot();

        TerritoryMapViewport viewport = context.viewport();
        int rawX = viewport.blockPixelX(blockX);
        int rawY = viewport.blockPixelY(blockZ);
        boolean inside = viewport.containsPixel(rawX, rawY, EDGE_PADDING);
        int centerX = inside ? rawX : viewport.clampPixelX(rawX, EDGE_PADDING);
        int centerY = inside ? rawY : viewport.clampPixelY(rawY, EDGE_PADDING);
        double directionX;
        double directionY;

        if (inside) {
            double angle = Math.toRadians(yaw);
            directionX = -Math.sin(angle);
            directionY = Math.cos(angle);
        } else {
            directionX = rawX - viewport.width() / 2.0D;
            directionY = rawY - viewport.height() / 2.0D;
            double length = Math.max(1.0D, Math.hypot(directionX, directionY));
            directionX /= length;
            directionY /= length;
        }

        drawArrow(graphics, context, centerX, centerY, directionX, directionY, inside);
    }

    private void drawArrow(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int centerX,
            int centerY,
            double directionX,
            double directionY,
            boolean inside
    ) {
        int length = inside ? 7 : 6;

        for (int step = -2; step <= length; step++) {
            int x = centerX + (int) Math.round(directionX * step);
            int y = centerY + (int) Math.round(directionY * step);
            int color = step >= length - 1 ? 0xFFFFFFFF : GuildEngineTheme.JADE;
            context.fillClipped(graphics, x - 1, y - 1, x + 2, y + 2, color);
        }

        double sideX = directionY;
        double sideY = -directionX;
        int headX = centerX + (int) Math.round(directionX * length);
        int headY = centerY + (int) Math.round(directionY * length);
        for (int spread = 1; spread <= 3; spread++) {
            int backX = headX - (int) Math.round(directionX * spread);
            int backY = headY - (int) Math.round(directionY * spread);
            int leftX = backX + (int) Math.round(sideX * spread * 0.7D);
            int leftY = backY + (int) Math.round(sideY * spread * 0.7D);
            int rightX = backX - (int) Math.round(sideX * spread * 0.7D);
            int rightY = backY - (int) Math.round(sideY * spread * 0.7D);
            context.fillClipped(graphics, leftX, leftY, leftX + 2, leftY + 2, GuildEngineTheme.JADE);
            context.fillClipped(graphics, rightX, rightY, rightX + 2, rightY + 2, GuildEngineTheme.JADE);
        }

        context.fillClipped(graphics, centerX - 2, centerY - 2, centerX + 3, centerY + 3, 0xFFFFFFFF);
        context.fillClipped(graphics, centerX - 1, centerY - 1, centerX + 2, centerY + 2, GuildEngineTheme.JADE);
    }
}
