package net.swimmingtuna.lotm.entity.Model.Mobs;

import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.Mobs.DragonEntity;
import net.swimmingtuna.lotm.entity.Mobs.LOTMob;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class DragonModel extends GeoModel<DragonEntity> {

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getModelResource(DragonEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "geo/dragon.geo.json");
    }

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getTextureResource(DragonEntity entity) {
        if (entity.getTextureChoice() > 5) {
            return new ResourceLocation(LOTM.MOD_ID, "texture/entity/dragon_green.png");
        }
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/dragon.png");
    }

    @Override
    public ResourceLocation getAnimationResource(DragonEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "animations/dragon.animation.json");
    }

    @Override
    public void setCustomAnimations(DragonEntity animatable, long instanceId, AnimationState<DragonEntity> animationState) {

    }
}