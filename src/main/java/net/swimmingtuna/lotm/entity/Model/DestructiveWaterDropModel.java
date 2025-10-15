package net.swimmingtuna.lotm.entity.Model;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.DestructiveWaterDropEntity;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class DestructiveWaterDropModel extends GeoModel<DestructiveWaterDropEntity> {

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getModelResource(DestructiveWaterDropEntity animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "geo/destructive_water_drop.geo.json");
    }

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getTextureResource(DestructiveWaterDropEntity animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/destructive_water_drop.png");
    }

    @Override
    public ResourceLocation getAnimationResource(DestructiveWaterDropEntity animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "animations/orbit.animation.json");
    }

    @Override
    public void setCustomAnimations(DestructiveWaterDropEntity animatable, long instanceId, AnimationState<DestructiveWaterDropEntity> animationState) {
        CoreGeoBone nucleus = getAnimationProcessor().getBone("nucleus");
        if (nucleus != null) {
            float yaw = animatable.getYRot();
            nucleus.setRotY(yaw * Mth.DEG_TO_RAD);
        }
    }
}