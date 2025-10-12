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
import net.swimmingtuna.lotm.entity.LightningPillarEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class LightningPillarRenderer extends EntityRenderer<LightningPillarEntity> {
    private static final ResourceLocation DUMMY_TEXTURE = new ResourceLocation(LOTM.MOD_ID, "textures/entity/white.png");

    public LightningPillarRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(LightningPillarEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (entity.tickCount > 40) {
            float width = entity.getWidth();
            float height = entity.getHeight();
            float halfHeight = height / 2.0f;
            float rotation = (entity.tickCount + partialTicks) * 2.0f;
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(rotation));
            renderCube(poseStack, buffer, width, halfHeight, packedLight);
            poseStack.popPose();
        }

        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    private void renderCube(PoseStack poseStack, MultiBufferSource buffer, float width, float halfHeight, int packedLight) {
        // Use a custom RenderType that doesn't require a texture
        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.create(
                "lightning_pillar",
                com.mojang.blaze3d.vertex.DefaultVertexFormat.NEW_ENTITY,
                com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS,
                256,
                true,
                false,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderType.RENDERTYPE_LIGHTNING_SHADER)
                        .setTransparencyState(RenderType.NO_TRANSPARENCY)
                        .setWriteMaskState(RenderType.COLOR_DEPTH_WRITE)
                        .setCullState(RenderType.NO_CULL)
                        .setDepthTestState(RenderType.LEQUAL_DEPTH_TEST)
                        .createCompositeState(false)
        ));

        Matrix4f matrix4f = poseStack.last().pose();
        Matrix3f matrix3f = poseStack.last().normal();

        float halfWidth = width / 2.0f;

        float minX = -halfWidth;
        float maxX = halfWidth;
        float minY = -halfHeight;
        float maxY = halfHeight;
        float minZ = -halfWidth;
        float maxZ = halfWidth;

        // Front face
        addVertex(vertexConsumer, matrix4f, matrix3f, minX, minY, maxZ, 0, 0, 0, 0, 1, packedLight);
        addVertex(vertexConsumer, matrix4f, matrix3f, maxX, minY, maxZ, 1, 0, 0, 0, 1, packedLight);
        addVertex(vertexConsumer, matrix4f, matrix3f, maxX, maxY, maxZ, 1, 1, 0, 0, 1, packedLight);
        addVertex(vertexConsumer, matrix4f, matrix3f, minX, maxY, maxZ, 0, 1, 0, 0, 1, packedLight);

        // Back face
        addVertex(vertexConsumer, matrix4f, matrix3f, maxX, minY, minZ, 0, 0, 0, 0, -1, packedLight);
        addVertex(vertexConsumer, matrix4f, matrix3f, minX, minY, minZ, 1, 0, 0, 0, -1, packedLight);
        addVertex(vertexConsumer, matrix4f, matrix3f, minX, maxY, minZ, 1, 1, 0, 0, -1, packedLight);
        addVertex(vertexConsumer, matrix4f, matrix3f, maxX, maxY, minZ, 0, 1, 0, 0, -1, packedLight);

        // Left face
        addVertex(vertexConsumer, matrix4f, matrix3f, minX, minY, minZ, 0, 0, -1, 0, 0, packedLight);
        addVertex(vertexConsumer, matrix4f, matrix3f, minX, minY, maxZ, 1, 0, -1, 0, 0, packedLight);
        addVertex(vertexConsumer, matrix4f, matrix3f, minX, maxY, maxZ, 1, 1, -1, 0, 0, packedLight);
        addVertex(vertexConsumer, matrix4f, matrix3f, minX, maxY, minZ, 0, 1, -1, 0, 0, packedLight);

        // Right face
        addVertex(vertexConsumer, matrix4f, matrix3f, maxX, minY, maxZ, 0, 0, 1, 0, 0, packedLight);
        addVertex(vertexConsumer, matrix4f, matrix3f, maxX, minY, minZ, 1, 0, 1, 0, 0, packedLight);
        addVertex(vertexConsumer, matrix4f, matrix3f, maxX, maxY, minZ, 1, 1, 1, 0, 0, packedLight);
        addVertex(vertexConsumer, matrix4f, matrix3f, maxX, maxY, maxZ, 0, 1, 1, 0, 0, packedLight);

        // Top face
        addVertex(vertexConsumer, matrix4f, matrix3f, minX, maxY, maxZ, 0, 0, 0, 1, 0, packedLight);
        addVertex(vertexConsumer, matrix4f, matrix3f, maxX, maxY, maxZ, 1, 0, 0, 1, 0, packedLight);
        addVertex(vertexConsumer, matrix4f, matrix3f, maxX, maxY, minZ, 1, 1, 0, 1, 0, packedLight);
        addVertex(vertexConsumer, matrix4f, matrix3f, minX, maxY, minZ, 0, 1, 0, 1, 0, packedLight);

        // Bottom face
        addVertex(vertexConsumer, matrix4f, matrix3f, minX, minY, minZ, 0, 0, 0, -1, 0, packedLight);
        addVertex(vertexConsumer, matrix4f, matrix3f, maxX, minY, minZ, 1, 0, 0, -1, 0, packedLight);
        addVertex(vertexConsumer, matrix4f, matrix3f, maxX, minY, maxZ, 1, 1, 0, -1, 0, packedLight);
        addVertex(vertexConsumer, matrix4f, matrix3f, minX, minY, maxZ, 0, 1, 0, -1, 0, packedLight);
    }

    private void addVertex(VertexConsumer consumer, Matrix4f pose, Matrix3f normal, float x, float y, float z,
                           float u, float v, float normalX, float normalY, float normalZ, int packedLight) {
        consumer.vertex(pose, x, y, z)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(packedLight)
                .normal(normal, normalX, normalY, normalZ)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(LightningPillarEntity entity) {
        return DUMMY_TEXTURE;
    }
}