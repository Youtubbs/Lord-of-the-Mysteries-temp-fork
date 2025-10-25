package net.swimmingtuna.lotm.blocks.stations.condensation_chamber.block;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public class CondensationChamberBlockRenderer extends GeoBlockRenderer<CondensationChamberBlockEntity> {
    public CondensationChamberBlockRenderer(BlockEntityRendererProvider.Context context) {
        super(new CondensationChamberBlockModel());
    }
}
