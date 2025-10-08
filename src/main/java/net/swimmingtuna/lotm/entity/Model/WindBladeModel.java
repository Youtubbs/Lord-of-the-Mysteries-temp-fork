package net.swimmingtuna.lotm.entity.Model;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.WindBladeEntity;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class WindBladeModel extends GeoModel<WindBladeEntity> {

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getModelResource(WindBladeEntity spaceFragmentationEntity) {
        return new ResourceLocation(LOTM.MOD_ID, "geo/air_slash.geo.json");
    }

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getTextureResource(WindBladeEntity spaceFragmentationEntity) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/air_slash.png");
    }

    @Override
    public ResourceLocation getAnimationResource(WindBladeEntity spaceFragmentationEntity) {
        return new ResourceLocation(LOTM.MOD_ID, "animations/air_slash.animation.json");
    }

    @Override
    public void setCustomAnimations(WindBladeEntity animatable, long instanceId, AnimationState<WindBladeEntity> animationState) {
        CoreGeoBone door = getAnimationProcessor().getBone("slash");
        if (door != null) {
            float yaw = animatable.getYRot();
            door.setRotY(yaw * Mth.DEG_TO_RAD);
        }
    }
}
