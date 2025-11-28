package net.swimmingtuna.lotm.entity.Model;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.BlackEntity;
import net.swimmingtuna.lotm.entity.DestructiveWaterDropEntity;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class BlackEntityModel extends GeoModel<BlackEntity> {

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getModelResource(BlackEntity entity) {
        if (entity.isCube()) {
            return new ResourceLocation(LOTM.MOD_ID, "geo/black_cube.geo.json");
        } else if (entity.isCone()) {
            return new ResourceLocation(LOTM.MOD_ID, "geo/black_cone.geo.json");
        }
        return new ResourceLocation(LOTM.MOD_ID, "geo/black_cube.geo.json");
    }

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getTextureResource(BlackEntity entity) {
        if (entity.getSpace()) {
            return new ResourceLocation(LOTM.MOD_ID, "textures/space/space_texture.png");
        }
        if (entity.isCube()) {
            return new ResourceLocation(LOTM.MOD_ID, "textures/entity/black_cube.png");
        } else if (entity.isCone()) {
            return new ResourceLocation(LOTM.MOD_ID, "textures/entity/black_cone.png");
        }
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/black_cube.png");
    }

    @Override
    public ResourceLocation getAnimationResource(BlackEntity entity) {
        return null;
    }
}
