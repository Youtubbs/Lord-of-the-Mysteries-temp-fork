package net.swimmingtuna.lotm.entity.Renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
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
        if (animatable.isCube()) {
            return new ResourceLocation(LOTM.MOD_ID, "textures/entity/black_cube.png");
        } else if (animatable.isCone()) {
            return new ResourceLocation(LOTM.MOD_ID, "textures/entity/black_cone.png");
        }
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/black_cube.png");
    }

    @Override
    protected void applyRotations(BlackEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTicks) {
        super.applyRotations(entity, poseStack, ageInTicks, rotationYaw, partialTicks);

        // Apply scaling based on entity data accessors
        float width = entity.getWidth();
        float height = entity.getHeight();
        float length = entity.getLength();

        poseStack.scale(width, height, length);

        // Apply rotations
        poseStack.mulPose(Axis.XP.rotationDegrees(entity.getXRot()));
        poseStack.mulPose(Axis.YP.rotationDegrees(entity.getYRot()));
    }
}