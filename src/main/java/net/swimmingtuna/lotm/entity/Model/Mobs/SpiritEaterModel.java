package net.swimmingtuna.lotm.entity.Model.Mobs;

import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.Mobs.AsmannEntity;
import net.swimmingtuna.lotm.entity.Mobs.SpiritEaterEntity;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class SpiritEaterModel extends GeoModel<SpiritEaterEntity> {

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getModelResource(SpiritEaterEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "geo/spirit_eater.geo.json");
    }

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getTextureResource(SpiritEaterEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/spirit_eater.png");
    }

    @Override
    public ResourceLocation getAnimationResource(SpiritEaterEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "animations/spirit_eater.animation.json");
    }

    @Override
    public void setCustomAnimations(SpiritEaterEntity animatable, long instanceId, AnimationState<SpiritEaterEntity> animationState) {

    }
}