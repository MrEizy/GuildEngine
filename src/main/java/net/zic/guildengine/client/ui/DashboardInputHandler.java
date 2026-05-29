package net.zic.guildengine.client.ui;

import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

public interface DashboardInputHandler {

    public boolean charTyped(CharacterEvent event);

    public boolean keyPressed(KeyEvent event);
}
