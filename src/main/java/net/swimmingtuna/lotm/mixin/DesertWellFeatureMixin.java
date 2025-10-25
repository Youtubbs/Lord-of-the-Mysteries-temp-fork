package net.swimmingtuna.lotm.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.DesertWellFeature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.swimmingtuna.lotm.init.BlockInit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(DesertWellFeature.class)
public class DesertWellFeatureMixin {

    /**
     * Runs after the vanilla desert well finishes generating, using the *final blockpos* used by vanilla.
     */
    @Inject(
            method = "place",
            at = @At("RETURN"),
            cancellable = true,
            locals = LocalCapture.CAPTURE_FAILSOFT
    )
    private void lotm$afterPlace(FeaturePlaceContext<NoneFeatureConfiguration> context,
                                 CallbackInfoReturnable<Boolean> cir,
                                 // ⬇ Capture the final local variables from the method
                                 WorldGenLevel worldgenlevel,
                                 BlockPos blockpos) {
        if (cir.getReturnValue()) {
            BlockPos floorPos = blockpos.below();

            if (worldgenlevel.getBlockState(floorPos).is(Blocks.SAND)
                    || worldgenlevel.getBlockState(floorPos).is(Blocks.SANDSTONE)) {

                worldgenlevel.setBlock(floorPos, BlockInit.WELL_SAND.get().defaultBlockState(), 2);
            }
        }
    }
}
