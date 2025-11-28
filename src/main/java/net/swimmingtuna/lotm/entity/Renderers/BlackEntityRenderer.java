package net.swimmingtuna.lotm.entity.Renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.BlackEntity;
import net.swimmingtuna.lotm.entity.Model.BlackEntityModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BlackEntityRenderer extends GeoEntityRenderer<BlackEntity> {

    public BlackEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new BlackEntityModel());
    }

    @Override
    public ResourceLocation getTextureLocation(BlackEntity animatable) {
        if (animatable.getSpace()) {
            return new ResourceLocation(LOTM.MOD_ID, "textures/space/space_texture.png");
        }
        if (animatable.isCube()) {
            return new ResourceLocation(LOTM.MOD_ID, "textures/entity/black_cube.png");
        } else if (animatable.isCone()) {
            return new ResourceLocation(LOTM.MOD_ID, "textures/entity/black_cone.png");
        }
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/black_cube.png");
    }

    @Override
    public void render(BlackEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        if (entity.isCone()) {
            float width = entity.getWidth();
            float height = entity.getHeight();
            float yaw = (float) Math.toRadians(entity.getCustomYaw());
            float forwardMultiplier = -1.23f;
            float sideMultiplier = 0.6f;

            float offsetX = (float) (-Math.sin(yaw) * width * forwardMultiplier + Math.cos(yaw) * width * sideMultiplier);
            float offsetZ = (float) (Math.cos(yaw) * width * forwardMultiplier + Math.sin(yaw) * width * sideMultiplier);

            poseStack.translate(-offsetX, height, -offsetZ);
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        poseStack.popPose();
    }

    @Override
    protected void applyRotations(BlackEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTicks) {
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getCustomYaw()));
        poseStack.mulPose(Axis.XP.rotationDegrees(entity.getCustomPitch()));
        float width = entity.getWidth();
        float height = entity.getHeight();
        float length = entity.getLength();
        poseStack.scale(width, height, length);
    }
}