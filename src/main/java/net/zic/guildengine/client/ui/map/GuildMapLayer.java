package net.zic.guildengine.client.ui.map;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public interface GuildMapLayer {
    void render(GuiGraphicsExtractor graphics, GuildMapRenderContext context);
}
