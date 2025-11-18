package net.swimmingtuna.lotm.blocks.stations.ritual_table.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;


public class RitualTableBlockRenderer extends GeoBlockRenderer<RitualTableBlockEntity> {
    public RitualTableBlockRenderer(BlockEntityRendererProvider.Context context) {
        super(new RitualTableBlockModel());
    }

    @Override
    public void postRender(PoseStack poseStack, RitualTableBlockEntity animatable, BakedGeoModel model, MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        super.postRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);

        ItemStack[] sacrifices = animatable.getSacrifices();

        if (sacrifices[0].isEmpty() && sacrifices[1].isEmpty()) {
            return;
        }
        ItemRenderer itemRenderer = Minecraft.getInstance().getItemRenderer();
        int lightLevel = getLightLevel(animatable.getLevel(), animatable.getBlockPos());

        if (!sacrifices[0].isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(-0.25f, 1.0625f, 0);
            poseStack.scale(0.35f, 0.35f, 0.35f);
            poseStack.mulPose(Axis.XP.rotationDegrees(90));

            itemRenderer.renderStatic(sacrifices[0], ItemDisplayContext.FIXED, lightLevel,
                    OverlayTexture.NO_OVERLAY, poseStack, bufferSource, animatable.getLevel(), 1);
            poseStack.popPose();
        }

        if (!sacrifices[1].isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(-0.75f, 1.0625f, 0);
            poseStack.scale(0.35f, 0.35f, 0.35f);
            poseStack.mulPose(Axis.XP.rotationDegrees(90));

            itemRenderer.renderStatic(sacrifices[1], ItemDisplayContext.FIXED, lightLevel,
                    OverlayTexture.NO_OVERLAY, poseStack, bufferSource, animatable.getLevel(), 1);
            poseStack.popPose();
        }
    }

    private int getLightLevel(Level level, BlockPos pos){
        int bLight = level.getBrightness(LightLayer.BLOCK, pos);
        int sLight = level.getBrightness(LightLayer.SKY, pos);
        return LightTexture.pack(bLight, sLight);
    }
}
