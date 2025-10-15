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

    @Override
    public ResourceLocation getModelResource(ShadowlessDemonicWolfEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "geo/shadowless_demonic_wolf.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(ShadowlessDemonicWolfEntity entity) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/shadowless_demonic_wolf.png");
    }

    @Override
    public ResourceLocation getAnimationResource(ShadowlessDemonicWolfEntity entity) {
        if (entity.isHowling()) {
            return new ResourceLocation(LOTM.MOD_ID, "animations/demonwolfhowl.animation.json");
        } else if (entity.isLunging()) {
            return new ResourceLocation(LOTM.MOD_ID, "animations/demonwolflunge.animation.json");
        } else if (entity.isSprinting()) {
            return new ResourceLocation(LOTM.MOD_ID, "animations/demonwolfsprint.animation.json");
        } else if (entity.getDeltaMovement().horizontalDistanceSqr() > 1.0E-6) {
            return new ResourceLocation(LOTM.MOD_ID, "animations/demonwolfwalk.animation.json");
        } else {
            return new ResourceLocation(LOTM.MOD_ID, "animations/demonwolfidle.animation.json");
        }
    }

    @Override
    public void setCustomAnimations(ShadowlessDemonicWolfEntity animatable, long instanceId, AnimationState<ShadowlessDemonicWolfEntity> animationState) {
        CoreGeoBone head = getAnimationProcessor().getBone("head");

        if (head != null) {
            EntityModelData entityData = animationState.getData(DataTickets.ENTITY_MODEL_DATA);

            head.setRotX(entityData.headPitch() * Mth.DEG_TO_RAD);
            head.setRotY(entityData.netHeadYaw() * Mth.DEG_TO_RAD);
        }
    }
}