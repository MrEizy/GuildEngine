package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;

public final class GELoadingState extends GEEmptyState {

    public GELoadingState(UIFrame frame, int x, int y, int width, int height) {
        super(frame, x, y, width, height, Component.translatable("gui.guildengine.loading"));
    }
}
