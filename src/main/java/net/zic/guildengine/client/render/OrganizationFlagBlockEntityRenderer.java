package net.zic.guildengine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import net.zic.guildengine.client.render.emblem.EmblemPrimitive;
import net.zic.guildengine.client.render.emblem.EmblemRasterizer;
import net.zic.guildengine.client.render.emblem.EmblemRenderPlan;
import net.zic.guildengine.common.block.custom.OrganizationFlagBlockEntity;
import net.zic.guildengine.emblem.OrganizationEmblem;


public final class OrganizationFlagBlockEntityRenderer implements
        BlockEntityRenderer<OrganizationFlagBlockEntity, OrganizationFlagRenderState> {

    private static final float CLOTH_LEFT = 2.45F / 16.0F;
    private static final float CLOTH_BOTTOM = 4.65F / 16.0F;
    private static final float CLOTH_WIDTH = 10.35F / 16.0F;
    private static final float CLOTH_HEIGHT = 9.85F / 16.0F;


    private static final float FRONT_Z = 7.16F / 16.0F;
    private static final float BACK_Z = 8.84F / 16.0F;

    public OrganizationFlagBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public OrganizationFlagRenderState createRenderState() {
        return new OrganizationFlagRenderState();
    }

    @Override
    public void extractRenderState(
            OrganizationFlagBlockEntity blockEntity,
            OrganizationFlagRenderState state,
            float partialTick,
            Vec3 cameraPos,
            ModelFeatureRenderer.CrumblingOverlay crumblingOverlay
    ) {
        BlockEntityRenderer.super.extractRenderState(
                blockEntity,
                state,
                partialTick,
                cameraPos,
                crumblingOverlay
        );

        state.emblem = blockEntity.emblem();
        state.displayName = blockEntity.displayName();
    }

    @Override
    public void submit(
            OrganizationFlagRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState cameraState
    ) {
        OrganizationEmblem emblem = state.emblem == null
                ? OrganizationEmblem.defaultEmblem()
                : state.emblem;

        EmblemRenderPlan decal = EmblemRasterizer.flattenedDetailed(emblem);

        collector.submitCustomGeometry(
                poseStack,
                RenderTypes.debugQuads(),
                (pose, buffer) -> drawFace(pose, buffer, decal, FRONT_Z, false)
        );

        collector.submitCustomGeometry(
                poseStack,
                RenderTypes.debugQuads(),
                (pose, buffer) -> drawFace(pose, buffer, decal, BACK_Z, true)
        );
    }

    private static void drawFace(
            PoseStack.Pose pose,
            VertexConsumer buffer,
            EmblemRenderPlan decal,
            float z,
            boolean reverse
    ) {
        for (EmblemPrimitive primitive : decal.primitives()) {
            drawRectangle(pose, buffer, decal.canvasSize(), primitive, z, reverse);
        }
    }

    private static void drawRectangle(
            PoseStack.Pose pose,
            VertexConsumer buffer,
            int canvasSize,
            EmblemPrimitive primitive,
            float z,
            boolean reverse
    ) {
        float x1 = CLOTH_LEFT + CLOTH_WIDTH * primitive.left() / canvasSize;
        float x2 = CLOTH_LEFT + CLOTH_WIDTH * primitive.right() / canvasSize;
        float y1 = CLOTH_BOTTOM + CLOTH_HEIGHT * (canvasSize - primitive.bottom()) / canvasSize;
        float y2 = CLOTH_BOTTOM + CLOTH_HEIGHT * (canvasSize - primitive.top()) / canvasSize;

        if (!reverse) {
            vertex(pose, buffer, x1, y1, z, primitive.color());
            vertex(pose, buffer, x2, y1, z, primitive.color());
            vertex(pose, buffer, x2, y2, z, primitive.color());
            vertex(pose, buffer, x1, y2, z, primitive.color());
        } else {
            vertex(pose, buffer, x2, y1, z, primitive.color());
            vertex(pose, buffer, x1, y1, z, primitive.color());
            vertex(pose, buffer, x1, y2, z, primitive.color());
            vertex(pose, buffer, x2, y2, z, primitive.color());
        }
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
}
