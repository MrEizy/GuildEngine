package net.zic.guildengine.client.render.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.world.item.ItemStack;
import net.zic.guildengine.client.render.emblem.EmblemPrimitive;
import net.zic.guildengine.client.render.emblem.EmblemRasterizer;
import net.zic.guildengine.client.render.emblem.EmblemRenderPlan;
import net.zic.guildengine.content.item.custom.OrganizationTokenItem;
import net.zic.guildengine.features.emblem.OrganizationEmblem;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.function.Consumer;

public final class OrganizationTokenSpecialRenderer implements SpecialModelRenderer<OrganizationEmblem> {

    private static final float BADGE_LEFT = 0.11F;
    private static final float BADGE_BOTTOM = 0.11F;
    private static final float BADGE_SIZE = 0.78F;
    private static final float FRONT_Z = 0.515F;
    private static final float BACK_Z = 0.485F;
    private static final int EDGE_COLOR = 0xFF171410;

    @Override
    public OrganizationEmblem extractArgument(ItemStack stack) {
        return OrganizationTokenItem.emblem(stack);
    }

    @Override
    public void submit(
            OrganizationEmblem emblem,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int lightCoords,
            int overlayCoords,
            boolean hasFoil,
            int outlineColor
    ) {
        OrganizationEmblem displayedEmblem = emblem == null
                ? OrganizationEmblem.defaultEmblem()
                : emblem;
        EmblemRenderPlan plan = EmblemRasterizer.flattenedMarker(displayedEmblem);

        collector.submitCustomGeometry(
                poseStack,
                RenderTypes.debugQuads(),
                (pose, buffer) -> {
                    drawFace(pose, buffer, plan, FRONT_Z, false);
                    drawFace(pose, buffer, plan, BACK_Z, true);
                    drawEdges(pose, buffer);
                }
        );
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(BADGE_LEFT, BADGE_BOTTOM, BACK_Z));
        output.accept(new Vector3f(BADGE_LEFT + BADGE_SIZE, BADGE_BOTTOM + BADGE_SIZE, FRONT_Z));
    }

    private static void drawFace(
            PoseStack.Pose pose,
            VertexConsumer buffer,
            EmblemRenderPlan plan,
            float z,
            boolean reverse
    ) {
        for (EmblemPrimitive primitive : plan.primitives()) {
            float x1 = BADGE_LEFT + BADGE_SIZE * primitive.left() / plan.canvasSize();
            float x2 = BADGE_LEFT + BADGE_SIZE * primitive.right() / plan.canvasSize();
            float y1 = BADGE_BOTTOM + BADGE_SIZE * (plan.canvasSize() - primitive.bottom()) / plan.canvasSize();
            float y2 = BADGE_BOTTOM + BADGE_SIZE * (plan.canvasSize() - primitive.top()) / plan.canvasSize();

            if (reverse) {
                quad(pose, buffer, x2, y1, x1, y2, z, primitive.color());
            } else {
                quad(pose, buffer, x1, y1, x2, y2, z, primitive.color());
            }
        }
    }

    private static void drawEdges(PoseStack.Pose pose, VertexConsumer buffer) {
        float right = BADGE_LEFT + BADGE_SIZE;
        float top = BADGE_BOTTOM + BADGE_SIZE;

        sideQuad(pose, buffer, BADGE_LEFT, BADGE_BOTTOM, BADGE_LEFT, top, EDGE_COLOR);
        sideQuad(pose, buffer, right, top, right, BADGE_BOTTOM, EDGE_COLOR);
        sideQuad(pose, buffer, BADGE_LEFT, top, right, top, EDGE_COLOR);
        sideQuad(pose, buffer, right, BADGE_BOTTOM, BADGE_LEFT, BADGE_BOTTOM, EDGE_COLOR);
    }

    private static void sideQuad(
            PoseStack.Pose pose,
            VertexConsumer buffer,
            float x1,
            float y1,
            float x2,
            float y2,
            int color
    ) {
        vertex(pose, buffer, x1, y1, BACK_Z, color);
        vertex(pose, buffer, x2, y2, BACK_Z, color);
        vertex(pose, buffer, x2, y2, FRONT_Z, color);
        vertex(pose, buffer, x1, y1, FRONT_Z, color);
    }

    private static void quad(
            PoseStack.Pose pose,
            VertexConsumer buffer,
            float left,
            float bottom,
            float right,
            float top,
            float z,
            int color
    ) {
        vertex(pose, buffer, left, bottom, z, color);
        vertex(pose, buffer, right, bottom, z, color);
        vertex(pose, buffer, right, top, z, color);
        vertex(pose, buffer, left, top, z, color);
    }

    private static void vertex(
            PoseStack.Pose pose,
            VertexConsumer buffer,
            float x,
            float y,
            float z,
            int color
    ) {
        buffer.addVertex(pose.pose(), x, y, z).setColor(color);
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<OrganizationEmblem> {

        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }

        @Override
        public SpecialModelRenderer<OrganizationEmblem> bake(SpecialModelRenderer.BakingContext context) {
            return new OrganizationTokenSpecialRenderer();
        }
    }
}
