package net.swimmingtuna.lotm.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.swimmingtuna.lotm.attributes.ModAttributes;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightTexture.class)
public class LightTextureMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    /**
     * Injects right after vanilla night vision is applied to add custom attribute-based night vision
     * This happens after the vanilla night vision check but before darkness is applied
     */
    @Inject(
            method = "updateLightTexture",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/GameRenderer;getDarkenWorldAmount(F)F",
                    shift = At.Shift.BEFORE
            )
    )
    private void applyCustomNightVision(float pPartialTicks, CallbackInfo ci,
                                        @Local(ordinal = 1) Vector3f vector3f1) {

        if (this.minecraft.player == null) {
            return;
        }
        AttributeInstance attributeInstance = this.minecraft.player.getAttribute(ModAttributes.NIGHT_VISION.get());
        if (attributeInstance == null) {
            return;
        }
        double attributeValue = attributeInstance.getValue();
        if (attributeValue <= 0.0D) {
            return;
        }
        float nvFactor = (float) Mth.clamp(attributeValue / 3.0, 0.0, 1.0);
        if (nvFactor > 0.0F) {
            float maxComponent = Math.max(vector3f1.x(), Math.max(vector3f1.y(), vector3f1.z()));
            if (maxComponent < 1.0F) {
                float multiplier = 1.0F / maxComponent;
                Vector3f brightenedColor = new Vector3f(vector3f1).mul(multiplier);
                vector3f1.lerp(brightenedColor, nvFactor);
            }
        }
    }
}