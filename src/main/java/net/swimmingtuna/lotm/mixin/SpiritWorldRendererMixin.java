package net.swimmingtuna.lotm.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.shaders.Uniform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.swimmingtuna.lotm.world.worldgen.dimension.DimensionInit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelRenderer.class)
public class SpiritWorldRendererMixin {

    /*
    @WrapOperation(method = "renderChunkLayer", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/shaders/Uniform;set(FFF)V", ordinal = 0))
    public void renderLayer(Uniform instance, float pX, float pY, float pZ, Operation<Void> original) {
        Minecraft mc = Minecraft.getInstance();

        if (mc.level != null && mc.level.dimension().equals(DimensionInit.SPIRIT_WORLD_LEVEL_KEY) && mc.player != null) {
            if (Math.abs(mc.player.chunkPosition().x - pX) < 40 && Math.abs(mc.player.chunkPosition().z - pZ) < 40) {
                original.call(instance, pX, pY, pZ);
                return;
            }

            long seed = mc.player.chunkPosition().x * 341873128712L
                    + mc.player.chunkPosition().z * 132897987541L;

            float t = (mc.level.getGameTime() + mc.getDeltaFrameTime()) / 25f;

            float waveLength = 15f;
            float waveSpeed = 0.33f;
            float verticalAmp = 4f + (seed & 3);
            float horizontalAmp = 1.5f;

            float dirX = 1f;
            float dirZ = 0.7f;
            float length = (float) Math.sqrt(dirX * dirX + dirZ * dirZ);
            dirX /= length;
            dirZ /= length;

            float posAlongWave = pX * dirX + pZ * dirZ;

            float wavePhase = posAlongWave / waveLength - t * waveSpeed;
            float wave = (float) Math.sin(wavePhase * 2f * Math.PI);

            float swayX = -dirZ * horizontalAmp * wave;
            float swayZ = dirX * horizontalAmp * wave;

            float jitterX = (((seed >> 20) & 31) / 31f - 0.5f) * 0.15f;
            float jitterY = (((seed >> 26) & 31) / 31f - 0.5f) * 0.15f;
            float jitterZ = (((seed >> 30) & 31) / 31f - 0.5f) * 0.15f;

            float offsetX = swayX + jitterX;
            float offsetZ = swayZ + jitterZ;
            float offsetY = wave * verticalAmp + jitterY;

            float dx = mc.player.chunkPosition().x - pX;
            float dz = mc.player.chunkPosition().z - pZ;
            float dist = (float) Math.sqrt(dx * dx + dz * dz);
            float fade = Math.min(1f, dist / 140f);
            fade = fade * fade * (3f - 2f * fade);

            offsetX *= fade;
            offsetZ *= fade;
            offsetY *= fade;

            original.call(instance, pX + offsetX, pY + offsetY, pZ + offsetZ);

        } else {
            original.call(instance, pX, pY, pZ);
        }
    }
    
     */
}