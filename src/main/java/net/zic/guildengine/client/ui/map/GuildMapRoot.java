package net.zic.guildengine.client.ui.map;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.widgets.GEButton;
import org.lwjgl.glfw.GLFW;

import java.util.LinkedHashMap;
import java.util.Map;

public final class GuildMapRoot extends RenderableElement {

    private static final int SINGLE_ROW_HEIGHT = 28;
    private static final int STACKED_HEIGHT = 56;
    private static final int BUTTON_HEIGHT = 20;
    private static final int NORMAL_BUTTON_GAP = 4;
    private static final int COMPACT_BUTTON_GAP = 2;
    private static final int STACK_THRESHOLD = 780;
    private static final int COMPACT_THRESHOLD = 520;

    private final GuildMapCanvas canvas;
    private final GuildMapHud hud;
    private final GEButton centerButton;
    private final GEButton dimensionButton;
    private final GEButton territoriesButton;
    private final GEButton influenceButton;
    private final GEButton standardsButton;
    private final GEButton markersButton;
    private final GEButton gridButton;
    private final Map<GEButton, Runnable> buttonActions = new LinkedHashMap<>();
    private final Map<GEButton, ButtonBounds> buttonBounds = new LinkedHashMap<>();

    public GuildMapRoot(UIFrame frame, int width, int height) {
        super(frame, 0, 0);
        setWidth(width);
        setHeight(height);

        canvas = new GuildMapCanvas(frame, 0, SINGLE_ROW_HEIGHT, width, Math.max(1, height - SINGLE_ROW_HEIGHT));
        hud = new GuildMapHud(frame, width, SINGLE_ROW_HEIGHT, canvas);

        centerButton = actionButton(frame, 54, "gui.guildengine.map.center", canvas::recenterOnPlayer);
        dimensionButton = actionButton(frame, 72, "gui.guildengine.map.dimension", canvas::cycleDimension);
        territoriesButton = toggleButton(frame, 72, "gui.guildengine.map.layer.territories", true,
                selected -> canvas.context().setShowTerritories(selected));
        influenceButton = toggleButton(frame, 68, "gui.guildengine.map.layer.influence", true,
                selected -> canvas.context().setShowInfluence(selected));
        standardsButton = toggleButton(frame, 70, "gui.guildengine.map.layer.standards", true,
                selected -> canvas.context().setShowStandards(selected));
        markersButton = toggleButton(frame, 68, "gui.guildengine.map.layer.markers", true, selected -> {
            canvas.context().setShowWaypoints(selected);
            canvas.context().setShowPois(selected);
            canvas.context().setShowMembers(selected);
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
        addEventListener(EasyEvents.GLOBAL_MOUSE_DOWN_EVENT, this::onGlobalMouseDown);
        resizeTo(width, height);
    }

    public GuildMapCanvas canvas() {
        return canvas;
    }

    public void resizeTo(int width, int height) {
        int acceptedWidth = Math.max(1, width);
        boolean stacked = acceptedWidth < STACK_THRESHOLD;
        boolean compact = acceptedWidth < COMPACT_THRESHOLD;
        int hudHeight = stacked ? STACKED_HEIGHT : SINGLE_ROW_HEIGHT;
        int acceptedHeight = Math.max(hudHeight + 1, height);
        int gap = compact ? COMPACT_BUTTON_GAP : NORMAL_BUTTON_GAP;
        int buttonY = stacked ? 32 : 4;

        setWidth(acceptedWidth);
        setHeight(acceptedHeight);
        applyButtonWidths(compact);

        canvas.getPositioning().setX(0);
        canvas.getPositioning().setY(hudHeight);
        canvas.resizeTo(acceptedWidth, acceptedHeight - hudHeight);
        hud.resizeTo(acceptedWidth, hudHeight, stacked);

        int right = acceptedWidth - (compact ? 2 : 6);
        right = placeFromRight(gridButton, right, buttonY, gap);
        right = placeFromRight(markersButton, right, buttonY, gap);
        right = placeFromRight(standardsButton, right, buttonY, gap);
        right = placeFromRight(influenceButton, right, buttonY, gap);
        right = placeFromRight(territoriesButton, right, buttonY, gap);
        right = placeFromRight(dimensionButton, right, buttonY, gap);
        placeFromRight(centerButton, right, buttonY, gap);
    }

    private void onGlobalMouseDown(EasyEvent event) {
        if (!(event instanceof EasyMouseEvent mouseEvent)
                || mouseEvent.getMouseEvent() == null
                || mouseEvent.getMouseEvent().button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return;
        }
        var localPoint = globalToLocalPoint((float) mouseEvent.getMouseX(), (float) mouseEvent.getMouseY());
        for (Map.Entry<GEButton, Runnable> entry : buttonActions.entrySet()) {
            GEButton button = entry.getKey();
            ButtonBounds bounds = buttonBounds.get(button);
            if (!button.isDisabled()
                    && bounds != null
                    && bounds.contains(localPoint.x, localPoint.y)) {
                entry.getValue().run();
                return;
            }
        }
    }

    private GEButton actionButton(UIFrame frame, int width, String translationKey, Runnable action) {
        GEButton button = new GEButton(frame, 0, 4, width, BUTTON_HEIGHT,
                Component.translatable(translationKey), null);
        buttonActions.put(button, action);
        return button;
    }

    private GEButton toggleButton(
            UIFrame frame,
            int width,
            String translationKey,
            boolean initialValue,
            java.util.function.Consumer<Boolean> changed
    ) {
        GEButton button = new GEButton(frame, 0, 4, width, BUTTON_HEIGHT,
                Component.translatable(translationKey), null);
        button.setSelected(initialValue);
        buttonActions.put(button, () -> {
            boolean selected = !button.isSelected();
            button.setSelected(selected);
            changed.accept(selected);
        });
        return button;
    }

    private void applyButtonWidths(boolean compact) {
        centerButton.setWidth(compact ? 44 : 54);
        dimensionButton.setWidth(compact ? 64 : 72);
        territoriesButton.setWidth(compact ? 48 : 72);
        influenceButton.setWidth(compact ? 62 : 68);
        standardsButton.setWidth(compact ? 62 : 70);
        markersButton.setWidth(compact ? 52 : 68);
        gridButton.setWidth(compact ? 36 : 48);
    }

    private int placeFromRight(GEButton button, int right, int y, int gap) {
        int x = right - button.getWidth();
        button.getPositioning().setX(x);
        button.getPositioning().setY(y);
        buttonBounds.put(button, new ButtonBounds(x, y, button.getWidth(), BUTTON_HEIGHT));
        return x - gap;
    }

    private record ButtonBounds(int x, int y, int width, int height) {
        private boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }
}
