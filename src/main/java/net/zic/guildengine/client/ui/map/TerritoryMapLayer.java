package net.zic.guildengine.client.ui.map;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public interface TerritoryMapLayer {
    int priority();

    default boolean visible(TerritoryMapRenderContext context) {
        return true;
    }

    void render(GuiGraphicsExtractor graphics, TerritoryMapRenderContext context);
}
