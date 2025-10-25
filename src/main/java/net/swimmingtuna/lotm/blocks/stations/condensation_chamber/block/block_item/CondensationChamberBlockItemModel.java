package net.swimmingtuna.lotm.blocks.stations.condensation_chamber.block.block_item;

import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import software.bernie.geckolib.model.GeoModel;

public class CondensationChamberBlockItemModel extends GeoModel<CondensationChamberBlockItem> {

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getModelResource(CondensationChamberBlockItem animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "geo/condensation_chamber.geo.json");
    }

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getTextureResource(CondensationChamberBlockItem animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/block/condensation_chamber.png");
    }

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getAnimationResource(CondensationChamberBlockItem animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "animations/condensation_chamber.animation.json");
    }
}
