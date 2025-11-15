package net.swimmingtuna.lotm.entity.Model.Mobs;

import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.Mobs.AsmannEntity;
import net.swimmingtuna.lotm.entity.Mobs.InterdimensionalHunterEntity;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class InterdimensionalHunterModel extends GeoModel<InterdimensionalHunterEntity> {

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getModelResource(InterdimensionalHunterEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "geo/interdimensional_hunter.geo.json");
    }

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getTextureResource(InterdimensionalHunterEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/interdimensional_hunter.png");
    }

    @Override
    public ResourceLocation getAnimationResource(InterdimensionalHunterEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "animations/interdimensional_hunter.animation.json");
    }

    @Override
    public void setCustomAnimations(InterdimensionalHunterEntity animatable, long instanceId, AnimationState<InterdimensionalHunterEntity> animationState) {

    }
}