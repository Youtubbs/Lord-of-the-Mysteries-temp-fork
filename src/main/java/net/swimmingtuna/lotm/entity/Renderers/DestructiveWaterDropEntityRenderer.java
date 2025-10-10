package net.swimmingtuna.lotm.entity.Renderers;


import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.DestructiveWaterDropEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class DestructiveWaterDropEntityRenderer extends EntityRenderer<DestructiveWaterDropEntity> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(LOTM.MOD_ID, "textures/entity/white.png");

    public DestructiveWaterDropEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(DestructiveWaterDropEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        poseStack.pushPose();

        // Rotate the cube based on entity's age for continuous rotation
        float rotation = (entity.tickCount + partialTicks) * 2.0F;
        poseStack.mulPose(Axis.YP.rotationDegrees(rotation));
        poseStack.mulPose(Axis.XP.rotationDegrees(rotation * 0.7F));
        float size = 0.5F;
        poseStack.scale(size, size, size);

        VertexConsumer vertexConsumer = buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(entity)));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix4f = pose.pose();
        Matrix3f matrix3f = pose.normal();

        // Render cube with blue color (RGB: 0, 0.5, 1)
        renderCube(vertexConsumer, matrix4f, matrix3f, packedLight);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffers, packedLight);
    }

    private void renderCube(VertexConsumer consumer, Matrix4f matrix4f, Matrix3f matrix3f, int packedLight) {
        // Blue color (R, G, B, A)
        float r = 0.0F;
        float g = 0.5F;
        float b = 1.0F;
        float a = 0.8F; // Slight transparency

        // Front face
        addVertex(consumer, matrix4f, matrix3f, packedLight, -0.5F, -0.5F, 0.5F, 0, 0, r, g, b, a);
        addVertex(consumer, matrix4f, matrix3f, packedLight, 0.5F, -0.5F, 0.5F, 1, 0, r, g, b, a);
        addVertex(consumer, matrix4f, matrix3f, packedLight, 0.5F, 0.5F, 0.5F, 1, 1, r, g, b, a);
        addVertex(consumer, matrix4f, matrix3f, packedLight, -0.5F, 0.5F, 0.5F, 0, 1, r, g, b, a);

        // Back face
        addVertex(consumer, matrix4f, matrix3f, packedLight, 0.5F, -0.5F, -0.5F, 0, 0, r, g, b, a);
        addVertex(consumer, matrix4f, matrix3f, packedLight, -0.5F, -0.5F, -0.5F, 1, 0, r, g, b, a);
        addVertex(consumer, matrix4f, matrix3f, packedLight, -0.5F, 0.5F, -0.5F, 1, 1, r, g, b, a);
        addVertex(consumer, matrix4f, matrix3f, packedLight, 0.5F, 0.5F, -0.5F, 0, 1, r, g, b, a);

        // Top face
        addVertex(consumer, matrix4f, matrix3f, packedLight, -0.5F, 0.5F, 0.5F, 0, 0, r, g, b, a);
        addVertex(consumer, matrix4f, matrix3f, packedLight, 0.5F, 0.5F, 0.5F, 1, 0, r, g, b, a);
        addVertex(consumer, matrix4f, matrix3f, packedLight, 0.5F, 0.5F, -0.5F, 1, 1, r, g, b, a);
        addVertex(consumer, matrix4f, matrix3f, packedLight, -0.5F, 0.5F, -0.5F, 0, 1, r, g, b, a);

        // Bottom face
        addVertex(consumer, matrix4f, matrix3f, packedLight, -0.5F, -0.5F, -0.5F, 0, 0, r, g, b, a);
        addVertex(consumer, matrix4f, matrix3f, packedLight, 0.5F, -0.5F, -0.5F, 1, 0, r, g, b, a);
        addVertex(consumer, matrix4f, matrix3f, packedLight, 0.5F, -0.5F, 0.5F, 1, 1, r, g, b, a);
        addVertex(consumer, matrix4f, matrix3f, packedLight, -0.5F, -0.5F, 0.5F, 0, 1, r, g, b, a);

        // Right face
        addVertex(consumer, matrix4f, matrix3f, packedLight, 0.5F, -0.5F, 0.5F, 0, 0, r, g, b, a);
        addVertex(consumer, matrix4f, matrix3f, packedLight, 0.5F, -0.5F, -0.5F, 1, 0, r, g, b, a);
        addVertex(consumer, matrix4f, matrix3f, packedLight, 0.5F, 0.5F, -0.5F, 1, 1, r, g, b, a);
        addVertex(consumer, matrix4f, matrix3f, packedLight, 0.5F, 0.5F, 0.5F, 0, 1, r, g, b, a);

        // Left face
        addVertex(consumer, matrix4f, matrix3f, packedLight, -0.5F, -0.5F, -0.5F, 0, 0, r, g, b, a);
        addVertex(consumer, matrix4f, matrix3f, packedLight, -0.5F, -0.5F, 0.5F, 1, 0, r, g, b, a);
        addVertex(consumer, matrix4f, matrix3f, packedLight, -0.5F, 0.5F, 0.5F, 1, 1, r, g, b, a);
        addVertex(consumer, matrix4f, matrix3f, packedLight, -0.5F, 0.5F, -0.5F, 0, 1, r, g, b, a);
    }

    private void addVertex(VertexConsumer consumer, Matrix4f matrix4f, Matrix3f matrix3f, int packedLight,
                           float x, float y, float z, float u, float v, float r, float g, float b, float a) {
        consumer.vertex(matrix4f, x, y, z)
                .color(r, g, b, a)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(packedLight)
                .normal(matrix3f, 0, 1, 0)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(DestructiveWaterDropEntity entity) {
        return TEXTURE;
    }
}