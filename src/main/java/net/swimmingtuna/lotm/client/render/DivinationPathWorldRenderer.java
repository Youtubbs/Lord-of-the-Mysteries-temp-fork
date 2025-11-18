package net.swimmingtuna.lotm.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.swimmingtuna.lotm.client.DivinationRibbonClient;
import net.swimmingtuna.lotm.item.divination.DivinationConfig;
import net.swimmingtuna.lotm.item.divination.DivinationItemBase;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.util.LOTMRenderTypes;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.HashSet;
import java.util.Locale;
import java.util.UUID;

/**
 * Renders the divination ribbon path in-world using a custom RenderType that ignores depth testing,
 * so the path is visible through blocks. This complements the 2D GUI overlay and particles.
 */
@OnlyIn(Dist.CLIENT)
public final class DivinationPathWorldRenderer {
    private DivinationPathWorldRenderer() {}

    private static final Set<RenderLevelStageEvent.Stage> STAGES_LOGGED = new HashSet<>();
    private static final Set<RenderLevelStageEvent.Stage> DEBUG_SEEN_STAGES = new HashSet<>();
    private static final LogThrottle VISION_THROTTLE = new LogThrottle();
    private static final LogThrottle EMPTY_THROTTLE = new LogThrottle();
    private static final LogThrottle RENDER_THROTTLE = new LogThrottle();
    private static final LogThrottle CONTEXT_THROTTLE = new LogThrottle();
    private static final LogThrottle EVENT_THROTTLE = new LogThrottle();

    private static boolean loggingEnabled() {
        return DivinationConfig.DIVINATION_RIBBON_LOGGING;
    }

    public static void debugEventHook(RenderLevelStageEvent event) {
        if (!loggingEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        long gameTime = mc.level != null ? mc.level.getGameTime() : Long.MIN_VALUE;
        long nowMs = System.currentTimeMillis();
        RenderLevelStageEvent.Stage stage = event.getStage();
        if (stage == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            if (EVENT_THROTTLE.shouldLog(gameTime, 5, nowMs, 1000L)) {
                LOTM.LOGGER.info(
                        "[DivinationPathWorldRenderer] AFTER_PARTICLES stage heartbeat ribbons={} spiritVision={} levelPresent={} playerPresent={}",
                        DivinationRibbonClient.getRibbons().size(),
                        DivinationItemBase.SPIRIT_VISION,
                        mc.level != null,
                        mc.player != null
                );
            }
        } else if (DEBUG_SEEN_STAGES.add(stage)) {
            LOTM.LOGGER.info(
                    "[DivinationPathWorldRenderer] first saw stage {} (renderer still waits for AFTER_PARTICLES)",
                    stage
            );
        }
    }

    public static void render(RenderLevelStageEvent event) {
        RenderLevelStageEvent.Stage stage = event.getStage();
        if (stage != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            if (!STAGES_LOGGED.contains(stage)) {
                STAGES_LOGGED.add(stage);
                if (loggingEnabled()) {
                    LOTM.LOGGER.info("[DivinationPathWorldRenderer] skipping stage {} (waiting for AFTER_PARTICLES)", stage);
                }
            }
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        long gameTime = mc.level != null ? mc.level.getGameTime() : Long.MIN_VALUE;
        long nowMs = System.currentTimeMillis();

        if (mc.level == null || mc.player == null) {
            if (loggingEnabled() && CONTEXT_THROTTLE.shouldLog(gameTime, 20, nowMs, 2000L)) {
                LOTM.LOGGER.info("[DivinationPathWorldRenderer] skipping render: levelPresent={} playerPresent={} stage={}", mc.level != null, mc.player != null, stage);
            }
            return;
        }

        // Only draw when Spirit Vision is active and there are ribbons
        if (!DivinationItemBase.SPIRIT_VISION) {
            if (loggingEnabled() && VISION_THROTTLE.shouldLog(gameTime, 20, nowMs, 2000L)) {
                LOTM.LOGGER.info("[DivinationPathWorldRenderer] Spirit Vision disabled; cachedRibbons={}", DivinationRibbonClient.getRibbons().size());
            }
            return;
        }
        Map<java.util.UUID, DivinationRibbonClient.Ribbon> ribbons = DivinationRibbonClient.getRibbons();
        if (ribbons.isEmpty()) {
            if (loggingEnabled() && EMPTY_THROTTLE.shouldLog(gameTime, 20, nowMs, 2000L)) {
                LOTM.LOGGER.info("[DivinationPathWorldRenderer] no ribbons queued for rendering while Spirit Vision active");
            }
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        Vec3 cameraPos = event.getCamera().getPosition();
        Vec3 cameraForward = Vec3.directionFromRotation(event.getCamera().getXRot(), event.getCamera().getYRot()).normalize();
        MultiBufferSource.BufferSource bufferSource = Minecraft.getInstance().renderBuffers().bufferSource();

        poseStack.pushPose();
        poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        PoseStack.Pose pose = poseStack.last();
        Set<RenderType> usedTypes = new LinkedHashSet<>();
        int renderedRibbons = 0;
        int totalSegments = 0;
        int decoyCount = 0;
        int throughCount = 0;
        UUID sampleId = null;
        DivinationRibbonClient.Ribbon sampleRibbon = null;
        int skippedForPoints = 0;
        int skippedForAlpha = 0;
        int skippedForPassAlpha = 0;
        int segmentsDegenerate = 0;

        for (Map.Entry<java.util.UUID, DivinationRibbonClient.Ribbon> entry : ribbons.entrySet()) {
            DivinationRibbonClient.Ribbon ribbon = entry.getValue();
            List<Vec3> pts = ribbon.polyline;
            if (pts.size() < 2) {
                skippedForPoints++;
                continue;
            }

            int subdivisions = Math.max(2, (int) Math.ceil(ribbon.getThickness() * 2.0));
            if (subdivisions > 1) {
                pts = densifyPolyline(pts, subdivisions);
            }

            if (pts.size() < 2) {
                skippedForPoints++;
                continue;
            }

            float effectiveAlpha = ribbon.getAlpha();
            if (effectiveAlpha <= 0.01f) {
                skippedForAlpha++;
                continue;
            }

            int color = ribbon.color;
            boolean decoy = ribbon.isDecoy();
            float randomness = (float) Mth.clamp(ribbon.getRandomnessScale(), 0.0, 3.0);

            float r = ((color >> 16) & 0xFF) / 255f;
            float g = ((color >> 8) & 0xFF) / 255f;
            float b = (color & 0xFF) / 255f;

            float brightnessBoost = 1.25f - randomness * 0.1f;
            r = Mth.clamp(r * brightnessBoost, 0.0f, 1.0f);
            g = Mth.clamp(g * brightnessBoost, 0.0f, 1.0f);
            b = Mth.clamp(b * brightnessBoost, 0.0f, 1.0f);

            float whiteMix = 0.14f - randomness * 0.04f;
            r = Mth.clamp(r + whiteMix * (1.0f - r), 0.0f, 1.0f);
            g = Mth.clamp(g + whiteMix * (1.0f - g), 0.0f, 1.0f);
            b = Mth.clamp(b + whiteMix * (1.0f - b), 0.0f, 1.0f);

            float brightnessAlpha = Math.min(1.0f, effectiveAlpha + 0.24f * (1.0f - randomness * 0.25f));
            float totalThickness = Math.max(0.6f, ribbon.getThickness());
            int passes = Math.max(2, (int) Math.ceil(2.2f * totalThickness));
            float offsetMagnitude = (0.05f + randomness * 0.015f) * totalThickness;
            float jitterMagnitude = (float) (ribbon.getJitterScale() * 0.042f + ribbon.getNoiseMagnitude() * 0.018 * Math.max(0.25f, randomness + 0.1f));

            Vec3 axisA = ribbon.getOffsetAxisA();
            Vec3 axisB = ribbon.getOffsetAxisB();

            boolean forceThrough = shouldRenderThroughBlocks(ribbon);
            RenderType renderType = forceThrough
                    ? LOTMRenderTypes.DIVINATION_RIBBON_NO_DEPTH
                    : LOTMRenderTypes.DIVINATION_RIBBON;
            VertexConsumer consumer = bufferSource.getBuffer(renderType);
            usedTypes.add(renderType);
            boolean drewAny = false;

            for (int pass = 0; pass < passes; pass++) {
                float passWeight = passes <= 1 ? 0.5f : (float) pass / (float) (passes - 1);
                double angle = ribbon.getPhase() * 0.4 + pass * (Math.PI * 2.0 / Math.max(1, passes));
                double sin = Math.sin(angle);
                double cos = Math.cos(angle);

                Vec3 baseOffset = axisA.scale(sin * offsetMagnitude).add(axisB.scale(cos * offsetMagnitude));

                float passAlpha = brightnessAlpha / Math.max(1, passes);
                if (passes > 1) {
                    passAlpha = Math.min(1.0f, passAlpha * Mth.lerp(passWeight, 1.2f, 0.7f));
                }
                if (passAlpha <= 0.01f) {
                    skippedForPassAlpha++;
                    continue;
                }

                double waveScalar = 0.8 + randomness * 0.25 + passWeight * 0.1;
                float baseWidth = (0.085f + randomness * 0.012f) * totalThickness;
                float widthScale = passes <= 1 ? 1.0f : (float) Mth.lerp(passWeight, 1.25f, 0.65f);
                double halfWidth = Math.max(0.01d, baseWidth * widthScale * 0.5d);

                for (int i = 0; i < pts.size() - 1; i++) {
                    Vec3 p1 = pts.get(i);
                    Vec3 p2 = pts.get(i + 1);
                    double progressStart = i / (double) (pts.size() - 1);
                    double progressEnd = (i + 1) / (double) (pts.size() - 1);
                    double waveStart = Math.sin(ribbon.getPhase() + pass * 1.25 + progressStart * (3.4 + randomness * 0.6)) * jitterMagnitude * waveScalar;
                    double waveEnd = Math.sin(ribbon.getPhase() + pass * 1.25 + progressEnd * (3.4 + randomness * 0.6)) * jitterMagnitude * waveScalar;

                    double waveStartA = Math.sin(ribbon.getPhase() * 0.62 + progressStart * 4.6) * jitterMagnitude * waveScalar * 0.55;
                    double waveEndA = Math.sin(ribbon.getPhase() * 0.62 + progressEnd * 4.6 + 0.9) * jitterMagnitude * waveScalar * 0.55;

                    Vec3 noiseStart = ribbon.sampleNoise(progressStart, passWeight + randomness * 0.4);
                    Vec3 noiseEnd = ribbon.sampleNoise(progressEnd, passWeight + randomness * 0.4);

                    Vec3 worldP1 = p1.add(baseOffset)
                            .add(axisB.scale(waveStart))
                            .add(axisA.scale(waveStartA))
                            .add(noiseStart);
                    Vec3 worldP2 = p2.add(baseOffset)
                            .add(axisB.scale(waveEnd))
                            .add(axisA.scale(waveEndA))
                            .add(noiseEnd);

                    if (emitSegmentQuad(pose, consumer, cameraPos, cameraForward, worldP1, worldP2, halfWidth, r, g, b, passAlpha)) {
                        drewAny = true;
                        totalSegments++;
                    } else {
                        segmentsDegenerate++;
                    }
                }
            }

            if (drewAny) {
                renderedRibbons++;
                if (ribbon.isDecoy()) decoyCount++;
                if (forceThrough) throughCount++;
                if (sampleRibbon == null) {
                    sampleRibbon = ribbon;
                    sampleId = entry.getKey();
                }
            }
        }

        poseStack.popPose();

        for (RenderType type : usedTypes) {
            bufferSource.endBatch(type);
        }

        if (loggingEnabled() && RENDER_THROTTLE.shouldLog(gameTime, 20, nowMs, 1500L)) {
            if (renderedRibbons > 0 && sampleRibbon != null) {
                Vec3 start = sampleRibbon.polyline.isEmpty() ? Vec3.ZERO : sampleRibbon.polyline.get(0);
                Vec3 end = sampleRibbon.polyline.isEmpty() ? Vec3.ZERO : sampleRibbon.polyline.get(sampleRibbon.polyline.size() - 1);
                LOTM.LOGGER.info(String.format(Locale.ROOT,
                        "[DivinationPathWorldRenderer] drawSummary stage=%s rendered=%d considered=%d decoys=%d throughBlocks=%d segments=%d degenerate=%d skipPts=%d skipAlpha=%d skipPassAlpha=%d camera=(%.2f,%.2f,%.2f)",
                        stage,
                        renderedRibbons,
                        ribbons.size(),
                        decoyCount,
                        throughCount,
                        totalSegments,
                        segmentsDegenerate,
                        skippedForPoints,
                        skippedForAlpha,
                        skippedForPassAlpha,
                        cameraPos.x,
                        cameraPos.y,
                        cameraPos.z));
                LOTM.LOGGER.info(String.format(Locale.ROOT,
                        "[DivinationPathWorldRenderer] sample ribbon id=%s ttl=%d pts=%d alpha=%.3f thickness=%.3f start=%s end=%s",
                        sampleId,
                        sampleRibbon.ttl,
                        sampleRibbon.polyline.size(),
                        sampleRibbon.getAlpha(),
                        sampleRibbon.getThickness(),
                        start,
                        end));
            } else {
                LOTM.LOGGER.info(String.format(Locale.ROOT,
                        "[DivinationPathWorldRenderer] drawSummary stage=%s rendered=0 considered=%d skipPts=%d skipAlpha=%d skipPassAlpha=%d",
                        stage,
                        ribbons.size(),
                        skippedForPoints,
                        skippedForAlpha,
                        skippedForPassAlpha));
            }
        }
    }

    private static boolean shouldRenderThroughBlocks(DivinationRibbonClient.Ribbon ribbon) {
        float maxLevel = Math.max(1.0f, DivinationConfig.MAX_DIVINATION_LEVEL);
        float approxLevel = ribbon.getSkillFactor() * maxLevel;
        return approxLevel >= 6.99f;
    }

    private static boolean emitSegmentQuad(PoseStack.Pose pose, VertexConsumer consumer, Vec3 cameraPos, Vec3 fallbackView,
                                           Vec3 start, Vec3 end, double halfWidth, float r, float g, float b, float alpha) {
        if (alpha <= 0.0f) return false;

        Vec3 segment = end.subtract(start);
        if (segment.lengthSqr() < 1.0e-6) return false;

        Vec3 midPoint = start.add(end).scale(0.5);
        Vec3 toCamera = cameraPos.subtract(midPoint);
        Vec3 widthDir = segment.cross(toCamera);
        if (widthDir.lengthSqr() < 1.0e-6) {
            widthDir = segment.cross(fallbackView);
        }
        if (widthDir.lengthSqr() < 1.0e-6) {
            widthDir = segment.cross(new Vec3(0.0, 1.0, 0.0));
        }
        if (widthDir.lengthSqr() < 1.0e-6) {
            widthDir = segment.cross(new Vec3(1.0, 0.0, 0.0));
        }
        if (widthDir.lengthSqr() < 1.0e-6) return false;

        Vec3 offset = widthDir.normalize().scale(halfWidth);

        Vec3 v1 = start.add(offset);
        Vec3 v2 = start.subtract(offset);
        Vec3 v3 = end.subtract(offset);
        Vec3 v4 = end.add(offset);

        var matrix = pose.pose();
        consumer.vertex(matrix, (float) v1.x, (float) v1.y, (float) v1.z).color(r, g, b, alpha).endVertex();
        consumer.vertex(matrix, (float) v2.x, (float) v2.y, (float) v2.z).color(r, g, b, alpha).endVertex();
        consumer.vertex(matrix, (float) v3.x, (float) v3.y, (float) v3.z).color(r, g, b, alpha).endVertex();
        consumer.vertex(matrix, (float) v4.x, (float) v4.y, (float) v4.z).color(r, g, b, alpha).endVertex();
        return true;
    }

    private static List<Vec3> densifyPolyline(List<Vec3> input, int subdivisions) {
        if (subdivisions <= 1 || input.size() < 2) return input;
        List<Vec3> expanded = new java.util.ArrayList<>(input.size() * subdivisions);
        for (int i = 0; i < input.size() - 1; i++) {
            Vec3 start = input.get(i);
            Vec3 end = input.get(i + 1);
            expanded.add(start);
            for (int s = 1; s < subdivisions; s++) {
                double t = s / (double) subdivisions;
                double x = Mth.lerp(t, start.x, end.x);
                double y = Mth.lerp(t, start.y, end.y);
                double z = Mth.lerp(t, start.z, end.z);
                expanded.add(new Vec3(x, y, z));
            }
        }
        expanded.add(input.get(input.size() - 1));
        return expanded;
    }

    private static final class LogThrottle {
        private long lastGameTime = Long.MIN_VALUE;
        private long lastWallMs = 0L;

        boolean shouldLog(long gameTime, long minTickDelta, long nowMs, long minWallDeltaMs) {
            if (gameTime != Long.MIN_VALUE) {
                if (lastGameTime == Long.MIN_VALUE || gameTime - lastGameTime >= minTickDelta) {
                    lastGameTime = gameTime;
                    return true;
                }
            } else if (nowMs - lastWallMs >= minWallDeltaMs) {
                lastWallMs = nowMs;
                return true;
            }
            return false;
        }
    }
}
