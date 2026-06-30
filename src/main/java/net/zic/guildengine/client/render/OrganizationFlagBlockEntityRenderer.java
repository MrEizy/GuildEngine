package net.zic.guildengine.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.zic.guildengine.config.ClientConfig;
import net.zic.guildengine.client.render.emblem.EmblemPrimitive;
import net.zic.guildengine.client.render.emblem.EmblemRasterizer;
import net.zic.guildengine.client.render.emblem.EmblemRenderPlan;
import net.zic.guildengine.content.block.custom.OrganizationFlagBlockEntity;
import net.zic.guildengine.features.emblem.OrganizationEmblem;
import net.zic.guildengine.features.territory.TerritoryTier;
import org.jetbrains.annotations.NotNull;


public final class OrganizationFlagBlockEntityRenderer implements
        BlockEntityRenderer<OrganizationFlagBlockEntity, OrganizationFlagRenderState> {

    private static final float CLOTH_LEFT = 2.45F / 16.0F;
    private static final float CLOTH_BOTTOM = 4.65F / 16.0F;
    private static final float CLOTH_WIDTH = 10.35F / 16.0F;
    private static final float CLOTH_HEIGHT = 9.85F / 16.0F;

    private static final float FRONT_Z = 7.16F / 16.0F;
    private static final float BACK_Z = 8.84F / 16.0F;
    private static final int CURTAIN_SEGMENTS = 32;

    public OrganizationFlagBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public OrganizationFlagRenderState createRenderState() {
        return new OrganizationFlagRenderState();
    }

    @Override
    public int getViewDistance() {
        return 1024;
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public @NotNull AABB getRenderBoundingBox(OrganizationFlagBlockEntity blockEntity) {
        int radiusChunks = TerritoryTier.fromLevel(blockEntity.tierLevel()).radiusChunks();
        BlockPos position = blockEntity.getBlockPos();

        int centerChunkX = position.getX() >> 4;
        int centerChunkZ = position.getZ() >> 4;

        int minimumX = (centerChunkX - radiusChunks) << 4;
        int maximumX = (centerChunkX + radiusChunks + 1) << 4;
        int minimumZ = (centerChunkZ - radiusChunks) << 4;
        int maximumZ = (centerChunkZ + radiusChunks + 1) << 4;

        Level level = blockEntity.getLevel();
        int minimumY = level == null ? position.getY() - 4 : level.getMinY();
        int maximumY = level == null ? position.getY() + 384 : level.getMaxY();

        return new AABB(
                minimumX,
                minimumY,
                minimumZ,
                maximumX,
                maximumY,
                maximumZ
        );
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
        state.tierLevel = blockEntity.tierLevel();

        BlockPos position = blockEntity.getBlockPos();
        state.blockX = position.getX();
        state.blockY = position.getY();
        state.blockZ = position.getZ();

        Level level = blockEntity.getLevel();
        if (level != null) {
            state.minimumY = level.getMinY();
            state.maximumY = level.getMaxY();
        } else {
            state.minimumY = position.getY();
            state.maximumY = position.getY() + 96;
        }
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

        if (ClientConfig.TERRITORY_INFLUENCE_BEACONS.get()) {
            collector.submitCustomGeometry(
                    poseStack,
                    RenderTypes.debugQuads(),
                    (pose, buffer) -> drawInfluenceCurtain(pose, buffer, state, emblem)
            );
        }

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

    private static void drawInfluenceCurtain(
            PoseStack.Pose pose,
            VertexConsumer buffer,
            OrganizationFlagRenderState state,
            OrganizationEmblem emblem
    ) {
        int radiusChunks = TerritoryTier.fromLevel(state.tierLevel).radiusChunks();
        int centerChunkX = state.blockX >> 4;
        int centerChunkZ = state.blockZ >> 4;

        float minX = ((centerChunkX - radiusChunks) << 4) - state.blockX;
        float maxX = ((centerChunkX + radiusChunks + 1) << 4) - state.blockX;
        float minZ = ((centerChunkZ - radiusChunks) << 4) - state.blockZ;
        float maxZ = ((centerChunkZ + radiusChunks + 1) << 4) - state.blockZ;
        float bottomY = state.minimumY - state.blockY;
        float topY = state.maximumY - state.blockY;
        int baseColor = emblemTerritoryColor(emblem);

        drawVerticalGradientWall(pose, buffer, minX, minZ, maxX, minZ, bottomY, topY, baseColor);
        drawVerticalGradientWall(pose, buffer, maxX, minZ, maxX, maxZ, bottomY, topY, baseColor);
        drawVerticalGradientWall(pose, buffer, maxX, maxZ, minX, maxZ, bottomY, topY, baseColor);
        drawVerticalGradientWall(pose, buffer, minX, maxZ, minX, minZ, bottomY, topY, baseColor);
    }

    private static void drawVerticalGradientWall(
            PoseStack.Pose pose,
            VertexConsumer buffer,
            float x1,
            float z1,
            float x2,
            float z2,
            float bottomY,
            float topY,
            int baseColor
    ) {
        float height = Math.max(1.0F, topY - bottomY);

        for (int segment = 0; segment < CURTAIN_SEGMENTS; segment++) {
            float lowerFraction = segment / (float) CURTAIN_SEGMENTS;
            float upperFraction = (segment + 1) / (float) CURTAIN_SEGMENTS;
            float y1 = bottomY + height * lowerFraction;
            float y2 = bottomY + height * upperFraction;
            int lowerColor = withAlpha(baseColor, alphaAt(lowerFraction));
            int upperColor = withAlpha(baseColor, alphaAt(upperFraction));

            vertex(pose, buffer, x1, y1, z1, lowerColor);
            vertex(pose, buffer, x2, y1, z2, lowerColor);
            vertex(pose, buffer, x2, y2, z2, upperColor);
            vertex(pose, buffer, x1, y2, z1, upperColor);
        }
    }

    private static int alphaAt(float fraction) {
        float clamped = Math.max(0.0F, Math.min(1.0F, fraction));

        if (clamped < 0.35F) {
            float local = clamped / 0.35F;
            return Math.round(226.0F - 54.0F * local);
        }

        float local = (clamped - 0.35F) / 0.65F;
        float fade = (float) Math.pow(1.0F - local, 3.15D);
        return Math.round(172.0F * fade);
    }

    private static int emblemTerritoryColor(OrganizationEmblem emblem) {
        return emblem.backgroundColor().argb();
    }

    private static int withAlpha(int color, int alpha) {
        return ((alpha & 0xFF) << 24) | (color & 0x00FFFFFF);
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
