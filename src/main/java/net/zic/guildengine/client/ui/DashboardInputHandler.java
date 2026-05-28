package net.zic.guildengine.client.ui;

import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;


public interface DashboardInputHandler {

    boolean charTyped(CharacterEvent event);

    boolean keyPressed(KeyEvent event);
}
