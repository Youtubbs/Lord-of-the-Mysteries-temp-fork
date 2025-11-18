package net.swimmingtuna.lotm.client;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Client-side cache of anti-divination bubble snapshots streamed from the server.
 * Rendering layers can query this to draw the translucent spheres during Spirit Vision.
 */
public final class AntiDivinationBubbleClient {

    private static final Map<UUID, BubbleInstance> BUBBLES = new HashMap<>();

    private AntiDivinationBubbleClient() {}

    public static void handleUpdate(UUID ownerId, ResourceKey<Level> dimension, Vec3 center, float radius, boolean active, int ttl, boolean hidden, float antiStrength) {
        if (ownerId == null || dimension == null || center == null) {
            return;
        }
        int clampedTtl = Math.max(1, ttl);
        BubbleInstance instance = BUBBLES.computeIfAbsent(ownerId, BubbleInstance::new);
        instance.dimension = dimension;
        instance.center = center;
        instance.radius = Math.max(0.0f, radius);
        instance.active = active;
        instance.ttl = clampedTtl;
        instance.maxTtl = Math.max(1, clampedTtl);
        instance.hidden = hidden;
        instance.antiStrength = Math.max(0.0f, antiStrength);
    }

    public static void tick() {
        Iterator<BubbleInstance> iterator = BUBBLES.values().iterator();
        while (iterator.hasNext()) {
            BubbleInstance instance = iterator.next();
            if (instance.ttl > 0) {
                instance.ttl--;
            }
            if (instance.ttl <= 0 || instance.radius <= 0.01f) {
                iterator.remove();
            }
        }
    }

    public static Collection<BubbleInstance> getBubbles(ResourceKey<Level> dimension) {
        if (dimension == null || BUBBLES.isEmpty()) {
            return Collections.emptyList();
        }
        List<BubbleInstance> result = new ArrayList<>();
        for (BubbleInstance instance : BUBBLES.values()) {
            if (dimension.equals(instance.dimension)) {
                result.add(instance);
            }
        }
        return result;
    }

    public static final class BubbleInstance {
        public final UUID ownerId;
        public Vec3 center = Vec3.ZERO;
        public float radius = 0.0f;
        public boolean active = false;
        public int ttl = 0;
        public int maxTtl = 1;
        public ResourceKey<Level> dimension = Level.OVERWORLD;
    public boolean hidden = false;
    public float antiStrength = 0.0f;

        private BubbleInstance(UUID ownerId) {
            this.ownerId = ownerId;
        }

        public Vec3 getCenter() {
            return center;
        }

        public float getRadius() {
            return radius;
        }

        public float getRenderAlpha() {
            float baseAlpha = active ? 0.35f : 0.22f;
            if (hidden) {
                baseAlpha *= 0.55f;
            }
            if (active) {
                return baseAlpha;
            }
            float lifeFraction = maxTtl <= 0 ? 0.0f : Math.min(1.0f, ttl / (float) maxTtl);
            return baseAlpha * lifeFraction;
        }
    }
}
