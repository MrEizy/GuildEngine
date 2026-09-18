package net.zic.guildengine.client.ui.map;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.Minecraft;

public final class GuildMapFrame extends UIFrame {

    @Override
    public void onWindowResize(Minecraft minecraft) {
        updateDimensions(minecraft);
        if (getRoot() instanceof GuildMapRoot root) {
            root.resizeTo(getWidth(), getHeight());
        }
    }
}
