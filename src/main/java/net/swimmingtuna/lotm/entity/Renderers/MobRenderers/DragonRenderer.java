package net.swimmingtuna.lotm.entity.Renderers.MobRenderers;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.Mobs.DragonEntity;
import net.swimmingtuna.lotm.entity.Model.Mobs.DragonModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class DragonRenderer extends GeoEntityRenderer<DragonEntity> {

    public DragonRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new DragonModel());
    }

    @Override
    public ResourceLocation getTextureLocation(DragonEntity entity) {
        int textureChoice = entity.getTextureChoice();
        return switch (textureChoice) {
            case 1 -> new ResourceLocation(LOTM.MOD_ID, "textures/entity/dragon_dark_blue.png");
            case 2 -> new ResourceLocation(LOTM.MOD_ID, "textures/entity/dragon_dark_red.png");
            case 3 -> new ResourceLocation(LOTM.MOD_ID, "textures/entity/dragon_green.png");
            case 4 -> new ResourceLocation(LOTM.MOD_ID, "textures/entity/dragon_light_blue.png");
            case 5 -> new ResourceLocation(LOTM.MOD_ID, "textures/entity/dragon_light_green.png");
            default -> new ResourceLocation(LOTM.MOD_ID, "textures/entity/dragon.png");
        };
    }

    @Override
    public void render(DragonEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        if (!entity.isBaby()) {
            int sequence = entity.getCurrentSequence();
            float scaleAmount = 3.0f;
            if (sequence == 5) {
                scaleAmount = 4.2f;
            }
            if (sequence == 4) {
                scaleAmount = 6.0f;
            }
            if (sequence == 3) {
                scaleAmount = 10.0f;
            }
            poseStack.scale(scaleAmount, scaleAmount, scaleAmount);
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public boolean shouldRender(DragonEntity pLivingEntity, Frustum pCamera, double pCamX, double pCamY, double pCamZ) {
        return true;
    }
}