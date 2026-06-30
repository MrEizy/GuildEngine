package net.zic.guildengine.client.ui.widgets;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.render.emblem.EmblemPrimitive;
import net.zic.guildengine.client.render.emblem.EmblemRasterizer;
import net.zic.guildengine.client.render.emblem.EmblemRenderPlan;
import net.zic.guildengine.features.emblem.OrganizationEmblem;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;


public final class EmblemDisplay extends RenderableElement {

    private OrganizationEmblem emblem;

    public EmblemDisplay(UIFrame frame, int x, int y, int size) {
        this(frame, x, y, size, OrganizationEmblem.defaultEmblem());
    }

    public EmblemDisplay(
            UIFrame frame,
            int x,
            int y,
            int size,
            OrganizationDashboardPayload.EmblemView emblemView
    ) {
        this(frame, x, y, size, emblemView.toEmblem());
    }

    public EmblemDisplay(
            UIFrame frame,
            int x,
            int y,
            int size,
            OrganizationEmblem emblem
    ) {
        super(frame, x, y);
        this.emblem = emblem;
        setWidth(size);
        setHeight(size);
    }

    public void setEmblem(OrganizationEmblem emblem) {
        this.emblem = emblem;
    }

    @Override
    public void render(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        drawPlan(
                graphics,
                EmblemRasterizer.flattenedDetailed(emblem),
                0,
                0,
                Math.min(getWidth(), getHeight())
        );
    }

    public static void drawMarker(
            GuiGraphicsExtractor graphics,
            OrganizationEmblem emblem,
            int x,
            int y,
            int size
    ) {
        drawPlan(graphics, EmblemRasterizer.flattenedMarker(emblem), x, y, size);
    }

    private static void drawPlan(
            GuiGraphicsExtractor graphics,
            EmblemRenderPlan plan,
            int originX,
            int originY,
            int size
    ) {
        float scale = size / (float) plan.canvasSize();

        for (EmblemPrimitive primitive : plan.primitives()) {
            int left = originX + Math.round(primitive.left() * scale);
            int top = originY + Math.round(primitive.top() * scale);
            int right = Math.max(left + 1, originX + Math.round(primitive.right() * scale));
            int bottom = Math.max(top + 1, originY + Math.round(primitive.bottom() * scale));

            graphics.fill(left, top, right, bottom, primitive.color());
        }
    }
}
