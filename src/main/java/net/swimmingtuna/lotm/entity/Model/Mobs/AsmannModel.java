package net.swimmingtuna.lotm.entity.Model.Mobs;

import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.Mobs.AsmannEntity;
import net.swimmingtuna.lotm.entity.Mobs.ShadowlessDemonicWolfEntity;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class AsmannModel extends GeoModel<AsmannEntity> {

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getModelResource(AsmannEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "geo/asmann.geo.json");
    }

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getTextureResource(AsmannEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/asmann.png");
    }

    @Override
    public ResourceLocation getAnimationResource(AsmannEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "animations/asmann.animation.json");
    }

    @Override
    public void setCustomAnimations(AsmannEntity animatable, long instanceId, AnimationState<AsmannEntity> animationState) {

    }
}