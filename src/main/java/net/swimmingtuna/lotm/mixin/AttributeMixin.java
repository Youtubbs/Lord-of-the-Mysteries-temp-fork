package net.swimmingtuna.lotm.mixin;

import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Attributes.class)
public class AttributeMixin {

    @ModifyArg(
            method = "<clinit>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ai/attributes/RangedAttribute;<init>(Ljava/lang/String;DDD)V",
                    ordinal = 0  // MAX_HEALTH is the first RangedAttribute created
            ),
            index = 3  // The max value parameter (4th parameter, 0-indexed as 3)
    )
    private static double increaseMaxHealthCap(double original) {
        return 1000000.0;  // New max value
    }
}