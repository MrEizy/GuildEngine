package net.zic.guildengine.client.ui.map;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.widgets.GEButton;

public final class GuildMapRoot extends RenderableElement {

    private static final int HUD_HEIGHT = 28;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_GAP = 4;

    private final GuildMapCanvas canvas;
    private final GuildMapHud hud;
    private final GEButton centerButton;
    private final GEButton dimensionButton;
    private final GEButton territoriesButton;
    private final GEButton influenceButton;
    private final GEButton standardsButton;
    private final GEButton markersButton;
    private final GEButton gridButton;

    public GuildMapRoot(UIFrame frame, int width, int height) {
        super(frame, 0, 0);
        setWidth(width);
        setHeight(height);

        canvas = new GuildMapCanvas(frame, 0, HUD_HEIGHT, width, Math.max(1, height - HUD_HEIGHT));
        hud = new GuildMapHud(frame, width, HUD_HEIGHT, canvas);

        centerButton = new GEButton(frame, 0, 4, 54, BUTTON_HEIGHT,
                Component.translatable("gui.guildengine.map.center"), canvas::recenterOnPlayer);
        dimensionButton = new GEButton(frame, 0, 4, 72, BUTTON_HEIGHT,
                Component.translatable("gui.guildengine.map.dimension"), canvas::cycleDimension);
        territoriesButton = toggleButton(frame, 72, "gui.guildengine.map.layer.territories", true,
                selected -> canvas.context().setShowTerritories(selected));
        influenceButton = toggleButton(frame, 68, "gui.guildengine.map.layer.influence", true,
                selected -> canvas.context().setShowInfluence(selected));
        standardsButton = toggleButton(frame, 70, "gui.guildengine.map.layer.standards", true,
                selected -> canvas.context().setShowStandards(selected));
        markersButton = toggleButton(frame, 68, "gui.guildengine.map.layer.markers", true, selected -> {
            canvas.context().setShowWaypoints(selected);
            canvas.context().setShowPois(selected);
        });
        gridButton = toggleButton(frame, 48, "gui.guildengine.map.layer.grid", true,
                selected -> canvas.context().setShowGrid(selected));

        addChild(canvas);
        addChild(hud);
        addChild(centerButton);
        addChild(dimensionButton);
        addChild(territoriesButton);
        addChild(influenceButton);
        addChild(standardsButton);
        addChild(markersButton);
        addChild(gridButton);
        resizeTo(width, height);
    }

    public GuildMapCanvas canvas() {
        return canvas;
    }

    public void resizeTo(int width, int height) {
        int acceptedWidth = Math.max(1, width);
        int acceptedHeight = Math.max(HUD_HEIGHT + 1, height);
        setWidth(acceptedWidth);
        setHeight(acceptedHeight);
        canvas.getPositioning().setX(0);
        canvas.getPositioning().setY(HUD_HEIGHT);
        canvas.resizeTo(acceptedWidth, acceptedHeight - HUD_HEIGHT);
        hud.resizeTo(acceptedWidth, HUD_HEIGHT);

        int right = acceptedWidth - 6;
        right = placeFromRight(gridButton, right);
        right = placeFromRight(markersButton, right);
        right = placeFromRight(standardsButton, right);
        right = placeFromRight(influenceButton, right);
        right = placeFromRight(territoriesButton, right);
        right = placeFromRight(dimensionButton, right);
        placeFromRight(centerButton, right);
    }

    private static int placeFromRight(GEButton button, int right) {
        button.getPositioning().setX(right - button.getWidth());
        button.getPositioning().setY(4);
        return right - button.getWidth() - BUTTON_GAP;
    }

    private static GEButton toggleButton(
            UIFrame frame,
            int width,
            String translationKey,
            boolean initialValue,
            java.util.function.Consumer<Boolean> changed
    ) {
        final GEButton[] holder = new GEButton[1];
        GEButton button = new GEButton(frame, 0, 4, width, BUTTON_HEIGHT,
                Component.translatable(translationKey), () -> {
            boolean selected = !holder[0].isSelected();
            holder[0].setSelected(selected);
            changed.accept(selected);
        });
        holder[0] = button;
        button.setSelected(initialValue);
        return button;
    }
}
