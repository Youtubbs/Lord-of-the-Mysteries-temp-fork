package net.swimmingtuna.lotm.entity.Renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.swimmingtuna.lotm.entity.BlackEntity;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

public class BlackEntityRenderer extends EntityRenderer<BlackEntity> {

    public BlackEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BlackEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        AABB aabb = entity.getCustomAABB();
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-entityYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(entity.getXRot()));
        VertexConsumer consumer = buffer.getBuffer(RenderType.gui());
        Matrix4f matrix = poseStack.last().pose();
        drawQuad(consumer, matrix,
                aabb.minX, aabb.minY, aabb.maxZ,
                aabb.maxX, aabb.minY, aabb.maxZ,
                aabb.maxX, aabb.maxY, aabb.maxZ,
                aabb.minX, aabb.maxY, aabb.maxZ);

        // Back face (negative Z)
        drawQuad(consumer, matrix,
                aabb.maxX, aabb.minY, aabb.minZ,
                aabb.minX, aabb.minY, aabb.minZ,
                aabb.minX, aabb.maxY, aabb.minZ,
                aabb.maxX, aabb.maxY, aabb.minZ);

        // Top face (positive Y)
        drawQuad(consumer, matrix,
                aabb.minX, aabb.maxY, aabb.maxZ,
                aabb.maxX, aabb.maxY, aabb.maxZ,
                aabb.maxX, aabb.maxY, aabb.minZ,
                aabb.minX, aabb.maxY, aabb.minZ);

        // Bottom face (negative Y)
        drawQuad(consumer, matrix,
                aabb.minX, aabb.minY, aabb.minZ,
                aabb.maxX, aabb.minY, aabb.minZ,
                aabb.maxX, aabb.minY, aabb.maxZ,
                aabb.minX, aabb.minY, aabb.maxZ);

        // Right face (positive X)
        drawQuad(consumer, matrix,
                aabb.maxX, aabb.minY, aabb.maxZ,
                aabb.maxX, aabb.minY, aabb.minZ,
                aabb.maxX, aabb.maxY, aabb.minZ,
                aabb.maxX, aabb.maxY, aabb.maxZ);

        // Left face (negative X)
        drawQuad(consumer, matrix,
                aabb.minX, aabb.minY, aabb.minZ,
                aabb.minX, aabb.minY, aabb.maxZ,
                aabb.minX, aabb.maxY, aabb.maxZ,
                aabb.minX, aabb.maxY, aabb.minZ);

        poseStack.popPose();
    }

    private void drawQuad(VertexConsumer consumer, Matrix4f matrix,
                          double x1, double y1, double z1,
                          double x2, double y2, double z2,
                          double x3, double y3, double z3,
                          double x4, double y4, double z4) {
        // First triangle
        consumer.vertex(matrix, (float) x1, (float) y1, (float) z1)
                .color(0, 0, 0, 255)
                .uv(0, 0)
                .overlayCoords(0, 10)
                .uv2(240, 240)
                .normal(0, 1, 0)
                .endVertex();

        consumer.vertex(matrix, (float) x2, (float) y2, (float) z2)
                .color(0, 0, 0, 255)
                .uv(0, 0)
                .overlayCoords(0, 10)
                .uv2(240, 240)
                .normal(0, 1, 0)
                .endVertex();

        consumer.vertex(matrix, (float) x3, (float) y3, (float) z3)
                .color(0, 0, 0, 255)
                .uv(0, 0)
                .overlayCoords(0, 10)
                .uv2(240, 240)
                .normal(0, 1, 0)
                .endVertex();

        // Second triangle
        consumer.vertex(matrix, (float) x1, (float) y1, (float) z1)
                .color(0, 0, 0, 255)
                .uv(0, 0)
                .overlayCoords(0, 10)
                .uv2(240, 240)
                .normal(0, 1, 0)
                .endVertex();

        consumer.vertex(matrix, (float) x3, (float) y3, (float) z3)
                .color(0, 0, 0, 255)
                .uv(0, 0)
                .overlayCoords(0, 10)
                .uv2(240, 240)
                .normal(0, 1, 0)
                .endVertex();

        consumer.vertex(matrix, (float) x4, (float) y4, (float) z4)
                .color(0, 0, 0, 255)
                .uv(0, 0)
                .overlayCoords(0, 10)
                .uv2(240, 240)
                .normal(0, 1, 0)
                .endVertex();
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(BlackEntity entity) {
        return new ResourceLocation("lotm", "textures/block/black.png");
    }
}