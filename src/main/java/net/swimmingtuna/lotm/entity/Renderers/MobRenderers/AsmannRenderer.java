package net.swimmingtuna.lotm.entity.Renderers.MobRenderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.Mobs.AsmannEntity;
import net.swimmingtuna.lotm.entity.Model.Mobs.AsmannModel;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class AsmannRenderer extends GeoEntityRenderer<AsmannEntity> {

    public AsmannRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new AsmannModel());
    }

    @Override
    public ResourceLocation getTextureLocation(AsmannEntity animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/asmann.png");
    }

    @Override
    public void render(AsmannEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        if (!entity.isBaby()) {
            poseStack.scale(3.0f, 3.0f, 3.0f);
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public RenderType getRenderType(AsmannEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
        if (animatable.shouldBeTransluscent()) {
            return RenderType.entityTranslucent(texture);
        }
        return super.getRenderType(animatable, texture, bufferSource, partialTick);
    }

    @Override
    public void actuallyRender(PoseStack poseStack, AsmannEntity animatable, BakedGeoModel model, RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        // Default colors
        float r = red;
        float g = green;
        float b = blue;

        // Apply color tints based on active timers
        if (animatable.getTrickFreezeTimer() >= 1) {
            // Blue tint
            r = 0.5f;
            g = 0.7f;
            b = 1.0f;
        } else if (animatable.getTrickBurnTimer() >= 1) {
            // Orange tint
            r = 1.0f;
            g = 0.6f;
            b = 0.2f;
        } else if (animatable.getTrickWindTimer() >= 1) {
            // Dark gray tint
            r = 0.3f;
            g = 0.3f;
            b = 0.3f;
        } else if (animatable.getTrickFogTimer() >= 1) {
            // White tint
            r = 1.0f;
            g = 1.0f;
            b = 1.0f;
        } else if (animatable.getFrenzyTimer() >= 1) {
            // Black tint
            r = 0.2f;
            g = 0.2f;
            b = 0.2f;
        } else if (animatable.getPsycheStormTimer() >= 1) {
            // Red tint
            r = 1.0f;
            g = 0.2f;
            b = 0.2f;
        } else if (animatable.getAweTimer() >= 1) {
            // Cyan tint
            r = 0.2f;
            g = 0.9f;
            b = 1.0f;
        }
        if (animatable.shouldBeTransluscent()) {
            alpha = 0.05f;
        }

        super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, r, g, b, alpha);
    }
}