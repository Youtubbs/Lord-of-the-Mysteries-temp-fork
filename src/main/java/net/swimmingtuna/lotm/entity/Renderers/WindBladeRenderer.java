package net.swimmingtuna.lotm.entity.Renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.entity.Model.SpaceRiftModel;
import net.swimmingtuna.lotm.entity.Model.WindBladeModel;
import net.swimmingtuna.lotm.entity.SpaceRiftEntity;
import net.swimmingtuna.lotm.entity.WindBladeEntity;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class WindBladeRenderer extends GeoEntityRenderer<WindBladeEntity> {
    public WindBladeRenderer(EntityRendererProvider.Context context) {
        super(context, new WindBladeModel());
    }

    @Override
    public void render(WindBladeEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(entity.getRoll()));
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(WindBladeEntity rift) {
        return new ResourceLocation(LOTM.MOD_ID, "textures/entity/air_slash.png");
    }
}
