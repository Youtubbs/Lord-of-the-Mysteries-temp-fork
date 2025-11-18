package net.swimmingtuna.lotm.blocks.stations.ritual_table.block.block_item;

import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.blocks.stations.condensation_chamber.block.block_item.CondensationChamberBlockItem;
import software.bernie.geckolib.model.GeoModel;

public class RitualTableBlockItemModel extends GeoModel<RitualTableBlockItem> {

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getModelResource(RitualTableBlockItem animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "geo/ritual_table.geo.json");
    }

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getTextureResource(RitualTableBlockItem animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/block/ritual_table.png");
    }

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getAnimationResource(RitualTableBlockItem animatable) {
        return new ResourceLocation(LOTM.MOD_ID, "animations/ritual_table.animation.json");
    }
}