package net.swimmingtuna.lotm.entity.Renderers.MobRenderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.Mobs.AsmannEntity;
import net.swimmingtuna.lotm.entity.Mobs.InterdimensionalHunterEntity;
import net.swimmingtuna.lotm.entity.Model.Mobs.AsmannModel;
import net.swimmingtuna.lotm.entity.Model.Mobs.InterdimensionalHunterModel;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class InterdimensionalHunterRenderer extends GeoEntityRenderer<InterdimensionalHunterEntity> {

    public InterdimensionalHunterRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new InterdimensionalHunterModel());
    }

    @Override
    public ResourceLocation getTextureLocation(InterdimensionalHunterEntity animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/interdimensional_hunter.png");
    }

    @Override
    public void render(InterdimensionalHunterEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        if (!entity.isBaby()) {
            poseStack.scale(3.0f, 3.0f, 3.0f);
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public RenderType getRenderType(InterdimensionalHunterEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
        return super.getRenderType(animatable, texture, bufferSource, partialTick);
    }
}