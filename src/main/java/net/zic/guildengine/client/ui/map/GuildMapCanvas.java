package net.zic.guildengine.client.ui.map;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.GuildEngine;
import net.zic.guildengine.client.map.GuildMapCamera;
import net.zic.guildengine.client.map.GuildMapOverlayState;
import net.zic.guildengine.client.map.GuildMapSession;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.map.layer.GuildMapGridLayer;
import net.zic.guildengine.client.ui.map.layer.GuildMapInfluenceLayer;
import net.zic.guildengine.client.ui.map.layer.GuildMapMarkerLayer;
import net.zic.guildengine.client.ui.map.layer.GuildMapPlayerLayer;
import net.zic.guildengine.client.ui.map.layer.GuildMapStandardLayer;
import net.zic.guildengine.client.ui.map.layer.GuildMapTerrainLayer;
import net.zic.guildengine.client.ui.map.layer.GuildMapTerritoryLayer;

import java.util.List;

public final class GuildMapCanvas extends RenderableElement {

    private static final List<GuildMapLayer> LAYERS = List.of(
            new GuildMapTerrainLayer(),
            new GuildMapTerritoryLayer(),
            new GuildMapInfluenceLayer(),
            new GuildMapGridLayer(),
            new GuildMapStandardLayer(),
            new GuildMapMarkerLayer(),
            new GuildMapPlayerLayer()
    );

    private final GuildMapCamera camera;
    private final GuildMapRenderContext context;
    private boolean dragging;
    private double lastMouseX;
    private double lastMouseY;
    private int cursorLocalX = Integer.MIN_VALUE;
    private int cursorLocalY = Integer.MIN_VALUE;

    public GuildMapCanvas(UIFrame frame, int x, int y, int width, int height) {
        super(frame, x, y);
        setWidth(width);
        setHeight(height);

        Minecraft minecraft = Minecraft.getInstance();
        double centerX = minecraft.player == null ? 0.0D : minecraft.player.getX();
        double centerZ = minecraft.player == null ? 0.0D : minecraft.player.getZ();
        camera = new GuildMapCamera(centerX, centerZ);
        context = new GuildMapRenderContext(camera, GuildMapSession.currentDimensionId(), width, height);

        addEventListener(EasyEvents.GLOBAL_MOUSE_MOVE_EVENT, this::onMouseMoved);
        addEventListener(EasyEvents.GLOBAL_MOUSE_DOWN_EVENT, this::onMouseDown);
        addEventListener(EasyEvents.GLOBAL_MOUSE_DRAG_EVENT, this::onMouseDragged);
        addEventListener(EasyEvents.GLOBAL_MOUSE_UP_EVENT, this::onMouseUp);
        addEventListener(EasyEvents.GLOBAL_MOUSE_SCROLL_EVENT, this::onMouseScrolled);
    }

    public GuildMapCamera camera() {
        return camera;
    }

    public GuildMapRenderContext context() {
        return context;
    }

    public boolean cursorInside() {
        return cursorLocalX >= 0 && cursorLocalY >= 0 && cursorLocalX < getWidth() && cursorLocalY < getHeight();
    }

    public int cursorBlockX() {
        return cursorInside() ? (int) Math.floor(camera.worldX(cursorLocalX, getWidth())) : Integer.MIN_VALUE;
    }

    public int cursorBlockZ() {
        return cursorInside() ? (int) Math.floor(camera.worldZ(cursorLocalY, getHeight())) : Integer.MIN_VALUE;
    }

    public void recenterOnPlayer() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        context.setDimensionId(minecraft.level.dimension().identifier().toString());
        camera.setCenter(minecraft.player.getX(), minecraft.player.getZ());
    }


    public void cycleDimension() {
        var overlay = GuildMapOverlayState.payload();
        if (overlay == null || overlay.availableDimensions().isEmpty()) {
            return;
        }
        int current = overlay.availableDimensions().indexOf(context.dimensionId());
        int next = current < 0 ? 0 : (current + 1) % overlay.availableDimensions().size();
        context.setDimensionId(overlay.availableDimensions().get(next));
    }

    public void resizeTo(int width, int height) {
        setWidth(Math.max(1, width));
        setHeight(Math.max(1, height));
        context.setSize(getWidth(), getHeight());
    }

    @Override
    public RenderableElement getHighestPriorityChildWithBoundedPoint(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY
    ) {
        return null;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        context.setSize(getWidth(), getHeight());
        if (context.dimensionId().isBlank()) {
            context.setDimensionId(GuildMapSession.currentDimensionId());
        }
        GuildMapOverlayState.requestIfNeeded(context.dimensionId(), camera, getWidth(), getHeight());

        for (GuildMapLayer layer : LAYERS) {
            try {
                layer.render(graphics, context);
            } catch (RuntimeException exception) {
                GuildEngine.LOGGER.error("Guild map layer failed: {}", layer.getClass().getName(), exception);
            }
        }

        graphics.fill(0, 0, getWidth(), 1, GuildEngineTheme.BORDER_BRIGHT);
        graphics.fill(0, getHeight() - 1, getWidth(), getHeight(), GuildEngineTheme.BORDER_BRIGHT);
        graphics.fill(0, 0, 1, getHeight(), GuildEngineTheme.BORDER_BRIGHT);
        graphics.fill(getWidth() - 1, 0, getWidth(), getHeight(), GuildEngineTheme.BORDER_BRIGHT);
    }

    private void onMouseMoved(EasyEvent event) {
        if (event instanceof EasyMouseEvent mouseEvent) {
            updateCursor(mouseEvent);
        }
    }

    private void onMouseDown(EasyEvent event) {
        if (!(event instanceof EasyMouseEvent mouseEvent) || !isPointBounded(mouseEvent.getMouseX(), mouseEvent.getMouseY())) {
            return;
        }
        updateCursor(mouseEvent);
        dragging = true;
        lastMouseX = cursorLocalX;
        lastMouseY = cursorLocalY;
    }

    private void onMouseDragged(EasyEvent event) {
        if (!dragging || !(event instanceof EasyMouseEvent mouseEvent)) {
            return;
        }
        updateCursor(mouseEvent);
        double deltaX = cursorLocalX - lastMouseX;
        double deltaY = cursorLocalY - lastMouseY;
        camera.panPixels(deltaX, deltaY);
        lastMouseX = cursorLocalX;
        lastMouseY = cursorLocalY;
    }

    private void onMouseUp(EasyEvent event) {
        dragging = false;
        if (event instanceof EasyMouseEvent mouseEvent) {
            updateCursor(mouseEvent);
        }
    }

    private void onMouseScrolled(EasyEvent event) {
        if (!(event instanceof EasyMouseEvent mouseEvent) || !isPointBounded(mouseEvent.getMouseX(), mouseEvent.getMouseY())) {
            return;
        }
        updateCursor(mouseEvent);
        camera.zoomAt(cursorLocalX, cursorLocalY, getWidth(), getHeight(), mouseEvent.getScrollY());
    }

    private void updateCursor(EasyMouseEvent mouseEvent) {
        var localPoint = globalToLocalPoint((float) mouseEvent.getMouseX(), (float) mouseEvent.getMouseY());
        cursorLocalX = (int) Math.floor(localPoint.x);
        cursorLocalY = (int) Math.floor(localPoint.y);
    }
}
