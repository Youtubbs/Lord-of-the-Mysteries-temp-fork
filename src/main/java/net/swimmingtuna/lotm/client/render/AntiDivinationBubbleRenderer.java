package net.swimmingtuna.lotm.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.swimmingtuna.lotm.client.AntiDivinationBubbleClient;
import net.swimmingtuna.lotm.client.ClientConfigs;
import net.swimmingtuna.lotm.item.divination.DivinationItemBase;
import net.swimmingtuna.lotm.util.LOTMRenderTypes;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * Draws the translucent anti-divination spheres during Spirit Vision.
 */
@OnlyIn(Dist.CLIENT)
public final class AntiDivinationBubbleRenderer {

    private static final int LATITUDE_STEPS = 16;
    private static final int LONGITUDE_STEPS = 32;

    private AntiDivinationBubbleRenderer() {}
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (!DivinationItemBase.SPIRIT_VISION) {
            return;
        }
        if (!ClientConfigs.DIVINATION_RIBBON_ENABLED.get()) {
            return;
        }

        Collection<AntiDivinationBubbleClient.BubbleInstance> bubbles = AntiDivinationBubbleClient.getBubbles(mc.level.dimension());
        if (bubbles.isEmpty()) {
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        Vec3 cameraPos = event.getCamera().getPosition();
        poseStack.pushPose();
        poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        PoseStack.Pose pose = poseStack.last();

        MultiBufferSource.BufferSource bufferSource = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer consumer = bufferSource.getBuffer(LOTMRenderTypes.DIVINATION_BUBBLE);
        Set<RenderType> usedTypes = new HashSet<>();
        usedTypes.add(LOTMRenderTypes.DIVINATION_BUBBLE);

        for (AntiDivinationBubbleClient.BubbleInstance bubble : bubbles) {
            float alpha = bubble.getRenderAlpha();
            if (alpha <= 0.01f) {
                continue;
            }
            drawSphere(pose, consumer, bubble.getCenter(), bubble.getRadius(), alpha, bubble.hidden);
        }

        poseStack.popPose();
        usedTypes.forEach(bufferSource::endBatch);
    }

    private static void drawSphere(PoseStack.Pose pose, VertexConsumer consumer, Vec3 center, float radius, float alpha, boolean hidden) {
        if (radius <= 0.1f) {
            return;
        }
        float baseGray = hidden ? 0.72f : 0.62f;
        float highlightGray = hidden ? 0.88f : 0.86f;

        for (int lat = 0; lat < LATITUDE_STEPS; lat++) {
            double theta1 = -Math.PI / 2.0 + lat * Math.PI / LATITUDE_STEPS;
            double theta2 = -Math.PI / 2.0 + (lat + 1) * Math.PI / LATITUDE_STEPS;

            for (int lon = 0; lon < LONGITUDE_STEPS; lon++) {
                double phi = 2.0 * Math.PI * lon / LONGITUDE_STEPS;
                double nextPhi = 2.0 * Math.PI * (lon + 1) / LONGITUDE_STEPS;

                Vec3 v1 = sampleSphere(center, radius, theta1, phi);
                Vec3 v2 = sampleSphere(center, radius, theta2, phi);
                Vec3 v3 = sampleSphere(center, radius, theta2, nextPhi);
                Vec3 v4 = sampleSphere(center, radius, theta1, nextPhi);

                float mix = (float) Math.max(Math.abs(Math.sin(theta1)), Math.abs(Math.sin(theta2)));
                float r = baseGray + (highlightGray - baseGray) * mix;
                float g = r;
                float b = r;

                addQuad(pose, consumer, v1, v2, v3, v4, r, g, b, alpha);
            }
        }
    }

    private static Vec3 sampleSphere(Vec3 center, float radius, double theta, double phi) {
        double cosTheta = Math.cos(theta);
        double sinTheta = Math.sin(theta);
        double cosPhi = Math.cos(phi);
        double sinPhi = Math.sin(phi);
        double x = center.x + radius * cosTheta * cosPhi;
        double y = center.y + radius * sinTheta;
        double z = center.z + radius * cosTheta * sinPhi;
        return new Vec3(x, y, z);
    }

    private static void addQuad(PoseStack.Pose pose, VertexConsumer consumer, Vec3 v1, Vec3 v2, Vec3 v3, Vec3 v4,
                                float r, float g, float b, float alpha) {
        consumer.vertex(pose.pose(), (float) v1.x, (float) v1.y, (float) v1.z).color(r, g, b, alpha).endVertex();
        consumer.vertex(pose.pose(), (float) v2.x, (float) v2.y, (float) v2.z).color(r, g, b, alpha * 0.92f).endVertex();
        consumer.vertex(pose.pose(), (float) v3.x, (float) v3.y, (float) v3.z).color(r, g, b, alpha * 0.92f).endVertex();
        consumer.vertex(pose.pose(), (float) v4.x, (float) v4.y, (float) v4.z).color(r, g, b, alpha).endVertex();
    }
}
