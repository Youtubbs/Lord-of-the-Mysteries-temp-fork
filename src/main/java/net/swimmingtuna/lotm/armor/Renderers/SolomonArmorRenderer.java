package net.swimmingtuna.lotm.armor.Renderers;

import net.swimmingtuna.lotm.armor.DawnArmorItem;
import net.swimmingtuna.lotm.armor.Model.DawnArmorModel;
import net.swimmingtuna.lotm.armor.Model.SolomonArmorModel;
import net.swimmingtuna.lotm.armor.SolomonArmorItem;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public class SolomonArmorRenderer extends GeoArmorRenderer<SolomonArmorItem> {
    public SolomonArmorRenderer() {
        super(new SolomonArmorModel());
    }
}
