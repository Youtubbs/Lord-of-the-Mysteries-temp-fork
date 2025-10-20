package net.swimmingtuna.lotm.entity.Model.Mobs;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.Mobs.ShadowlessDemonicWolfEntity;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class ShadowlessDemonicWolfModel extends GeoModel<ShadowlessDemonicWolfEntity> {

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getModelResource(ShadowlessDemonicWolfEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "geo/shadowless_demonic_wolf.geo.json");
    }

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getTextureResource(ShadowlessDemonicWolfEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/shadowless_demonic_wolf.png");
    }

    @Override
    public ResourceLocation getAnimationResource(ShadowlessDemonicWolfEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "animations/demonwolf.animation.json");
    }

    @Override
    public void setCustomAnimations(ShadowlessDemonicWolfEntity animatable, long instanceId, AnimationState<ShadowlessDemonicWolfEntity> animationState) {
        // Additional custom animations can be added here if needed
        // Currently keeping it simple to prevent spinning issues

        // You can add custom bone rotations here based on the lunge state if desired
        // For example, tilting the body forward during lunge:
        /*
        CoreGeoBone body = getAnimationProcessor().getBone("body");
        if (body != null && animatable.isLunging()) {
            float lungeProgress = (float) animatable.getLungeTicks() / 35.0f;
            body.setRotX(body.getRotX() + (lungeProgress * 0.3f));
        }
        */
    }
}