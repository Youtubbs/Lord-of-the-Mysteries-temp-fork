package net.swimmingtuna.lotm.entity.Renderers.MobRenderers;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.Mobs.GemDevouringWormEntity;
import net.swimmingtuna.lotm.entity.Mobs.ShadowlessDemonicWolfEntity;
import net.swimmingtuna.lotm.entity.Model.Mobs.GemDevouringWormModel;
import net.swimmingtuna.lotm.entity.Model.Mobs.ShadowlessDemonicWolfModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ShadowlessDemonicWolfRenderer extends GeoEntityRenderer<ShadowlessDemonicWolfEntity> {

    public ShadowlessDemonicWolfRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new ShadowlessDemonicWolfModel());
    }


    @Override
    public ResourceLocation getTextureLocation(ShadowlessDemonicWolfEntity animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/shadowless_demonic_wolf.png");
    }

    @Override
    public void render(ShadowlessDemonicWolfEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        if (entity.isBaby()) {
            poseStack.scale(0.4f,0.4f,0.4f);
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }
}
