package net.swimmingtuna.lotm.entity.Renderers.MobRenderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.Mobs.DeepSeaMarlinEntity;
import net.swimmingtuna.lotm.entity.Model.Mobs.DeepSeaMarlinModel;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class DeepSeaMarlinRenderer extends GeoEntityRenderer<DeepSeaMarlinEntity> {

    public DeepSeaMarlinRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new DeepSeaMarlinModel());
    }

    @Override
    public ResourceLocation getTextureLocation(DeepSeaMarlinEntity animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/deep_sea_marlin.png");
    }

    @Override
    public void render(DeepSeaMarlinEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        // Rotate on side and lock rotation when out of water (flopping fish)
        if (!entity.isInWater() && !entity.isInWaterOrBubble()) {
            poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(90.0F));
        }
        poseStack.mulPose(Axis.YN.rotationDegrees(90.0F));
        if (!entity.isBaby()) {
            poseStack.scale(1.0f, 1.0f, 1.0f);
        } else {
            poseStack.scale(0.5f, 0.5f, 0.5f);
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }
    @Override
    public RenderType getRenderType(DeepSeaMarlinEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
        if (animatable.getIsDashing()) {
            return RenderType.entityTranslucent(texture);
        }
        return super.getRenderType(animatable, texture, bufferSource, partialTick);
    }

    @Override
    public void actuallyRender(PoseStack poseStack, DeepSeaMarlinEntity animatable, BakedGeoModel model, RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        // Default colors
        float r = red;
        float g = green;
        float b = blue;

        // Apply color tints based on active timers
        if (animatable.getTrickElectricShockTimer() >= 1) {
            // Electric blue tint
            r = 0.3f;
            g = 0.6f;
            b = 1.0f;
        } else if (animatable.getTrickWindTimer() >= 1) {
            // White/gray tint
            r = 0.8f;
            g = 0.8f;
            b = 0.8f;
        } else if (animatable.getTrickFogTimer() >= 1) {
            // Misty white tint
            r = 0.9f;
            g = 0.9f;
            b = 1.0f;
        } else if (animatable.getIsDashing()) {
            // Purple portal tint when dashing
            r = 0.6f;
            g = 0.3f;
            b = 0.8f;
        }

        // Make translucent when dashing
        if (animatable.getIsDashing()) {
            alpha = 0.5f;
        }

        super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, r, g, b, alpha);
    }
}