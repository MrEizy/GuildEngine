package net.zic.guildengine.client.screen;

import net.lucent.easygui.screen.EasyScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.map.GuildMapSession;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.map.GuildMapFrame;
import net.zic.guildengine.client.ui.map.GuildMapRoot;

public final class GuildMapScreen extends EasyScreen {

    public GuildMapScreen() {
        super(Component.translatable("gui.guildengine.map.title"), createFrame());
    }

    private static GuildMapFrame createFrame() {
        GuildEngineTheme.applyClientPreferences();
        Minecraft minecraft = Minecraft.getInstance();
        GuildMapSession.tick(minecraft);
        GuildMapFrame frame = new GuildMapFrame();
        frame.setPauseGame(false);
        frame.onWindowResize(minecraft);
        frame.setRoot(new GuildMapRoot(frame, frame.getWidth(), frame.getHeight()));
        return frame;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        getUIFrame().run(graphics, mouseX, mouseY, partialTick);
    }
}
