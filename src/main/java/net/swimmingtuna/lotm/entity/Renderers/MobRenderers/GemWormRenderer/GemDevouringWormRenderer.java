package net.swimmingtuna.lotm.entity.Renderers.MobRenderers.GemWormRenderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.GemDevouringWormEntity;
import net.swimmingtuna.lotm.entity.Model.Mobs.GemDevouringWormModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class GemDevouringWormRenderer extends GeoEntityRenderer<GemDevouringWormEntity> {

    public GemDevouringWormRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GemDevouringWormModel());
    }


    @Override
    public ResourceLocation getTextureLocation(GemDevouringWormEntity animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/gem_devouring_worm_texture.png");
    }

    @Override
    public void render(GemDevouringWormEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        if (entity.isBaby()) {
            poseStack.scale(0.4f,0.4f,0.4f);
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }
}
