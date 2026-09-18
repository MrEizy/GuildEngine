package net.zic.guildengine.client.ui.map;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.GuildEngine;
import net.zic.guildengine.client.map.GuildMapCamera;
import net.zic.guildengine.client.map.GuildMapOverlayState;
import net.zic.guildengine.client.map.GuildMapSession;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.map.layer.GuildMapCompassLayer;
import net.zic.guildengine.client.ui.map.layer.GuildMapGridLayer;
import net.zic.guildengine.client.ui.map.layer.GuildMapGuildMemberLayer;
import net.zic.guildengine.client.ui.map.layer.GuildMapInfluenceLayer;
import net.zic.guildengine.client.ui.map.layer.GuildMapMarkerLayer;
import net.zic.guildengine.client.ui.map.layer.GuildMapPlayerLayer;
import net.zic.guildengine.client.ui.map.layer.GuildMapRegionLayer;
import net.zic.guildengine.client.ui.map.layer.GuildMapStandardLayer;
import net.zic.guildengine.client.ui.map.layer.GuildMapTerrainLayer;
import net.zic.guildengine.client.ui.map.layer.GuildMapTerritoryLayer;
import net.zic.guildengine.network.payload.GuildMapOverlayPayload;
import net.zic.guildengine.network.payload.GuildMapWaypointActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public final class GuildMapCanvas extends RenderableElement {

    private static final List<GuildMapLayer> LAYERS = List.of(
            new GuildMapTerrainLayer(),
            new GuildMapRegionLayer(),
            new GuildMapTerritoryLayer(),
            new GuildMapInfluenceLayer(),
            new GuildMapGridLayer(),
            new GuildMapStandardLayer(),
            new GuildMapMarkerLayer(),
            new GuildMapGuildMemberLayer(),
            new GuildMapPlayerLayer(),
            new GuildMapCompassLayer()
    );

    private final GuildMapCamera camera;
    private final GuildMapRenderContext context;
    private final GuildMapContextMenu contextMenu = new GuildMapContextMenu();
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
        contextMenu.close();
        context.setDimensionId(minecraft.level.dimension().identifier().toString());
        camera.setCenter(minecraft.player.getX(), minecraft.player.getZ());
    }

    public void cycleDimension() {
        var overlay = GuildMapOverlayState.payload();
        if (overlay == null || overlay.availableDimensions().isEmpty()) {
            return;
        }
        contextMenu.close();
        int current = overlay.availableDimensions().indexOf(context.dimensionId());
        int next = current < 0 ? 0 : (current + 1) % overlay.availableDimensions().size();
        context.setDimensionId(overlay.availableDimensions().get(next));
    }

    public void resizeTo(int width, int height) {
        setWidth(Math.max(1, width));
        setHeight(Math.max(1, height));
        context.setSize(getWidth(), getHeight());
        contextMenu.close();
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
        contextMenu.render(graphics, cursorLocalX, cursorLocalY);
    }

    private void onMouseMoved(EasyEvent event) {
        if (event instanceof EasyMouseEvent mouseEvent) {
            updateCursor(mouseEvent);
        }
    }

    private void onMouseDown(EasyEvent event) {
        if (!(event instanceof EasyMouseEvent mouseEvent)
                || mouseEvent.getMouseEvent() == null
                || !isPointBounded(mouseEvent.getMouseX(), mouseEvent.getMouseY())) {
            return;
        }
        updateCursor(mouseEvent);
        int button = mouseEvent.getMouseEvent().button();

        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            dragging = false;
            openContextMenu();
            return;
        }
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return;
        }
        if (contextMenu.isOpen()) {
            if (contextMenu.click(cursorLocalX, cursorLocalY)) {
                return;
            }
            contextMenu.close();
        }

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
        contextMenu.close();
        camera.zoomAt(cursorLocalX, cursorLocalY, getWidth(), getHeight(), mouseEvent.getScrollY());
    }

    private void openContextMenu() {
        if (!cursorInside()) {
            return;
        }
        int blockX = cursorBlockX();
        int blockZ = cursorBlockZ();
        int chunkX = blockX >> 4;
        int chunkZ = blockZ >> 4;
        GuildMapOverlayPayload overlay = context.overlay();
        List<GuildMapContextMenu.Entry> entries = new ArrayList<>();
        entries.add(GuildMapContextMenu.Entry.info(Component.literal(blockX + ", " + blockZ)));

        if (overlay != null) {
            for (GuildMapOverlayPayload.MemberView member : overlay.members()) {
                int memberX = context.blockScreenX(member.x() + 0.5D);
                int memberY = context.blockScreenY(member.z() + 0.5D);
                if (Math.abs(memberX - cursorLocalX) <= 9 && Math.abs(memberY - cursorLocalY) <= 9) {
                    entries.add(GuildMapContextMenu.Entry.info(Component.literal(member.displayName() + " • Guild Member")));
                    break;
                }
            }
            GuildMapOverlayPayload.ChunkOverlayView territory = context.chunkAt(chunkX, chunkZ);
            if (territory != null) {
                entries.add(GuildMapContextMenu.Entry.info(Component.literal(territory.organizationName() + " • " + territory.relationshipId())));
            }
            for (GuildMapOverlayPayload.StandardView standard : overlay.standards()) {
                int standardX = context.blockScreenX(standard.x() + 0.5D);
                int standardY = context.blockScreenY(standard.z() + 0.5D);
                if (Math.abs(standardX - cursorLocalX) <= 10 && Math.abs(standardY - cursorLocalY) <= 10) {
                    entries.add(GuildMapContextMenu.Entry.info(Component.literal(standard.displayName() + " • T" + standard.tier())));
                    break;
                }
            }
            for (OrganizationDashboardPayload.TerritoryMapPoiView poi : overlay.pois()) {
                int poiX = context.blockScreenX(poi.x() + 0.5D);
                int poiY = context.blockScreenY(poi.z() + 0.5D);
                if (Math.abs(poiX - cursorLocalX) <= 9 && Math.abs(poiY - cursorLocalY) <= 9) {
                    String text = poi.detail().isBlank() ? poi.label() : poi.label() + ": " + poi.detail();
                    entries.add(GuildMapContextMenu.Entry.info(Component.literal(text)));
                    break;
                }
            }
            int regionRows = 0;
            for (GuildMapOverlayPayload.RegionView region : overlay.regions()) {
                if (chunkX >= region.minimumChunkX() && chunkX <= region.maximumChunkX()
                        && chunkZ >= region.minimumChunkZ() && chunkZ <= region.maximumChunkZ()) {
                    String text = region.detail().isBlank() ? region.label() : region.label() + ": " + region.detail();
                    entries.add(GuildMapContextMenu.Entry.info(Component.literal(text)));
                    if (++regionRows >= 2) {
                        break;
                    }
                }
            }
        }

        OrganizationDashboardPayload.TerritoryMapWaypointView waypoint = waypointNearCursor(overlay);
        if (waypoint != null) {
            entries.add(GuildMapContextMenu.Entry.action(
                    Component.translatable("gui.guildengine.map.context.delete_waypoint", waypoint.displayName()),
                    () -> deleteWaypoint(waypoint.waypointId())
            ));
        } else {
            entries.add(GuildMapContextMenu.Entry.action(
                    Component.translatable("gui.guildengine.map.context.create_waypoint"),
                    () -> createWaypoint(blockX, blockZ)
            ));
        }
        entries.add(GuildMapContextMenu.Entry.action(
                Component.translatable("gui.guildengine.map.context.center_here"),
                () -> camera.setCenter(blockX + 0.5D, blockZ + 0.5D)
        ));
        entries.add(GuildMapContextMenu.Entry.action(
                Component.translatable("gui.guildengine.map.context.copy_coordinates"),
                () -> Minecraft.getInstance().keyboardHandler.setClipboard(blockX + ", " + blockZ)
        ));
        contextMenu.open(cursorLocalX, cursorLocalY, getWidth(), getHeight(), entries);
    }

    private OrganizationDashboardPayload.TerritoryMapWaypointView waypointNearCursor(GuildMapOverlayPayload overlay) {
        if (overlay == null) {
            return null;
        }
        for (OrganizationDashboardPayload.TerritoryMapWaypointView waypoint : overlay.waypoints()) {
            int x = context.blockScreenX(waypoint.x() + 0.5D);
            int y = context.blockScreenY(waypoint.z() + 0.5D);
            if (Math.abs(x - cursorLocalX) <= 8 && Math.abs(y - cursorLocalY) <= 8) {
                return waypoint;
            }
        }
        return null;
    }

    private void createWaypoint(int blockX, int blockZ) {
        Minecraft minecraft = Minecraft.getInstance();
        int blockY = minecraft.player == null ? 64 : minecraft.player.blockPosition().getY();
        ClientPacketDistributor.sendToServer(GuildMapWaypointActionPayload.create(
                context.dimensionId(),
                blockX,
                blockY,
                blockZ
        ));
        GuildMapOverlayState.invalidate();
    }

    private void deleteWaypoint(String waypointId) {
        ClientPacketDistributor.sendToServer(GuildMapWaypointActionPayload.delete(waypointId));
        GuildMapOverlayState.invalidate();
    }

    private void updateCursor(EasyMouseEvent mouseEvent) {
        var localPoint = globalToLocalPoint((float) mouseEvent.getMouseX(), (float) mouseEvent.getMouseY());
        cursorLocalX = (int) Math.floor(localPoint.x);
        cursorLocalY = (int) Math.floor(localPoint.y);
    }
}
