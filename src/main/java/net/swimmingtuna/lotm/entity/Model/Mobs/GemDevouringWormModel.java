package net.swimmingtuna.lotm.entity.Model.Mobs;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.GemDevouringWormEntity;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class GemDevouringWormModel extends GeoModel<GemDevouringWormEntity> {

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getModelResource(GemDevouringWormEntity gemDevouringWormEntity) {
        return new ResourceLocation(LOTM.MOD_ID, "geo/gem_devouring_worm.geo.json");
    }

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getTextureResource(GemDevouringWormEntity gemDevouringWormEntity) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/gem_devouring_worm_texture.png");
    }

    @Override
    public ResourceLocation getAnimationResource(GemDevouringWormEntity gemDevouringWormEntity) {
        return new ResourceLocation(LOTM.MOD_ID, "animations/gem_devouring_worm.animation.json");
    }

    /*
    @Override
    public void setCustomAnimations(GemDevouringWormEntity animatable, long instanceId, AnimationState<GemDevouringWormEntity> animationState) {
        CoreGeoBone head = getAnimationProcessor().getBone("head");

        if (head != null) {
            EntityModelData entityData = animationState.getData(DataTickets.ENTITY_MODEL_DATA);

            head.setRotX(entityData.headPitch() * Mth.DEG_TO_RAD);
            head.setRotY(entityData.netHeadYaw() * Mth.DEG_TO_RAD);
        }
    }

     */
}
