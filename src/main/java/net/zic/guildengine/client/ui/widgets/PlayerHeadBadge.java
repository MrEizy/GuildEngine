package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.zic.guildengine.client.ui.GuildEngineTheme;

import java.util.UUID;

public final class PlayerHeadBadge extends RenderableElement {

    private final UUID playerId;

    public PlayerHeadBadge(UIFrame frame, int x, int y, int size, String playerIdValue) {
        super(frame, x, y);
        this.playerId = parse(playerIdValue);
        setWidth(size);
        setHeight(size);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int size = Math.min(getWidth(), getHeight());

        graphics.fill(0, 0, size, size, GuildEngineTheme.PANEL);
        graphics.fill(0, 0, size, 1, GuildEngineTheme.BORDER_BRIGHT);
        graphics.fill(0, size - 1, size, size, GuildEngineTheme.BORDER_BRIGHT);
        graphics.fill(0, 0, 1, size, GuildEngineTheme.BORDER_BRIGHT);
        graphics.fill(size - 1, 0, size, size, GuildEngineTheme.BORDER_BRIGHT);

        Identifier skinTexture = resolveSkinTexture();
        int faceSize = Math.max(1, size - 2);

        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                skinTexture,
                1,
                1,
                8.0F,
                8.0F,
                faceSize,
                faceSize,
                8,
                8,
                64,
                64
        );

        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                skinTexture,
                1,
                1,
                40.0F,
                8.0F,
                faceSize,
                faceSize,
                8,
                8,
                64,
                64
        );
    }

    private Identifier resolveSkinTexture() {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.getConnection() != null) {
            PlayerInfo playerInfo = minecraft.getConnection().getPlayerInfo(playerId);

            if (playerInfo != null) {
                try {
                    return playerInfo.getSkin().body().texturePath();
                } catch (RuntimeException ignored) {
                }
            }
        }

        return DefaultPlayerSkin.getDefaultTexture();
    }

    private static UUID parse(String value) {
        try {
            return UUID.fromString(value);
        } catch (RuntimeException exception) {
            return new UUID(0L, 0L);
        }
    }
}
