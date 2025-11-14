package net.swimmingtuna.lotm.armor.Model;

import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.armor.DawnArmorItem;
import net.swimmingtuna.lotm.armor.SolomonArmorItem;
import software.bernie.geckolib.model.GeoModel;

public class SolomonArmorModel extends GeoModel<SolomonArmorItem> {

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getModelResource(SolomonArmorItem dawnArmorItem) {
        return new ResourceLocation(LOTM.MOD_ID, "geo/solomons_mask.geo.json");
    }

    @SuppressWarnings("removal")
    @Override
    public ResourceLocation getTextureResource(SolomonArmorItem dawnArmorItem) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/armor/solomons_mask.png");
    }

    @Override
    public ResourceLocation getAnimationResource(SolomonArmorItem dawnArmorItem) {
        return new ResourceLocation(LOTM.MOD_ID, "animations/solomons_mask.animation.json");
    }
}
