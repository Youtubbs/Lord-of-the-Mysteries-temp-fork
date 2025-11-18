package net.swimmingtuna.lotm.blocks.stations.ritual_table.block.block_item;

import software.bernie.geckolib.renderer.GeoItemRenderer;

public class RitualTableBlockItemRenderer extends GeoItemRenderer<RitualTableBlockItem> {
    public RitualTableBlockItemRenderer() {
        super(new RitualTableBlockItemModel());
    }
}