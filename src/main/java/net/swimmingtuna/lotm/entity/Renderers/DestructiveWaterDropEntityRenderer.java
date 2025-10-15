package net.swimmingtuna.lotm.entity.Renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.DestructiveWaterDropEntity;
import net.swimmingtuna.lotm.entity.Model.DestructiveWaterDropModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class DestructiveWaterDropEntityRenderer extends GeoEntityRenderer<DestructiveWaterDropEntity> {

    public DestructiveWaterDropEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new DestructiveWaterDropModel());
    }

    @Override
    public ResourceLocation getTextureLocation(DestructiveWaterDropEntity animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/destructive_water_drop.png");
    }

    @Override
    protected void applyRotations(DestructiveWaterDropEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTicks) {
        super.applyRotations(entity, poseStack, ageInTicks, rotationYaw, partialTicks);
        poseStack.scale(0.25F, 0.25F, 0.25F);
        poseStack.mulPose(Axis.XP.rotationDegrees(entity.getXRot()));
        poseStack.mulPose(Axis.YP.rotationDegrees(entity.getYRot()));
    }
}