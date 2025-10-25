package net.swimmingtuna.lotm.blocks.stations.condensation_chamber.block;

import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import software.bernie.geckolib.model.GeoModel;

public class CondensationChamberBlockModel extends GeoModel<CondensationChamberBlockEntity> {

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getModelResource(CondensationChamberBlockEntity animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "geo/condensation_chamber.geo.json");
    }

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getTextureResource(CondensationChamberBlockEntity animatable) {
        if(!CondensationChamberBlock.isMaster(animatable.getBlockState())) return new ResourceLocation(LOTM.MOD_ID, "textures/blank.png");
        return new ResourceLocation(LOTM.MOD_ID, "textures/block/condensation_chamber.png");
    }

    @Override
    public ResourceLocation getAnimationResource(CondensationChamberBlockEntity animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "animations/condensation_chamber.animation.json");
    }
}
