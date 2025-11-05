package net.swimmingtuna.lotm.entity.Renderers.MobRenderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.Mobs.SpiritEaterEntity;
import net.swimmingtuna.lotm.entity.Model.Mobs.SpiritEaterModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class SpiritEaterRenderer extends GeoEntityRenderer<SpiritEaterEntity> {

    public SpiritEaterRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new SpiritEaterModel());
    }

    @Override
    public ResourceLocation getTextureLocation(SpiritEaterEntity animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/spirit_eater.png");
    }

    @Override
    public void render(SpiritEaterEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(270.0F));
        poseStack.scale(4.0f, 4.0f, 4.0f);
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        poseStack.popPose();
    }

    @Override
    public RenderType getRenderType(SpiritEaterEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }
}