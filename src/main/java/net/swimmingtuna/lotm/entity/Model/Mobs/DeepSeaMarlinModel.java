package net.swimmingtuna.lotm.entity.Model.Mobs;

import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.Mobs.DeepSeaMarlinEntity;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class DeepSeaMarlinModel extends GeoModel<DeepSeaMarlinEntity> {

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getModelResource(DeepSeaMarlinEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "geo/deep_sea_marlin.geo.json");
    }

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getTextureResource(DeepSeaMarlinEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/deep_sea_marlin.png");
    }

    @Override
    public ResourceLocation getAnimationResource(DeepSeaMarlinEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "animations/deep_sea_marlin.animation.json");
    }

    @Override
    public void setCustomAnimations(DeepSeaMarlinEntity animatable, long instanceId, AnimationState<DeepSeaMarlinEntity> animationState) {

    }
}