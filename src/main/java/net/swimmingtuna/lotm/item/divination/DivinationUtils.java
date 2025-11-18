package net.swimmingtuna.lotm.item.divination;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Small utility helpers used by the divination system: noise application and
 * simple helpers. This is intentionally lightweight instead of adding a new
 * dependency for Perlin noise.
 */
public final class DivinationUtils {

    private DivinationUtils() {}

    /** Highest possible divination level used for scaling. */
    public static final int DIVINATION_MAX = DivinationConfig.MAX_DIVINATION_LEVEL;

    /**
     * Apply simple value-noise offsets to a polyline. The implementation uses a
     * deterministic Random seeded with the provided seed so different recipients
     * can receive different noisy polylines.
     *
     * @param input original polyline (not modified)
     * @param magnitude maximum offset in blocks
     * @param seed deterministic seed
     * @return new polyline with offsets applied
     */
    public static List<Vec3> applyNoiseToPolyline(List<Vec3> input, double magnitude, long seed) {
        List<Vec3> out = new ArrayList<>(input.size());
        Random rnd = new Random(seed);
        for (int i = 0; i < input.size(); i++) {
            Vec3 p = input.get(i);
            // Use per-point deterministic jitter - scaled by magnitude and a falloff
            double falloff = 1.0 - ((double) i / Math.max(1, input.size() - 1));
            double mx = (rnd.nextDouble() * 2.0 - 1.0) * magnitude * falloff;
            double my = (rnd.nextDouble() * 2.0 - 1.0) * magnitude * falloff * 0.5; // less vertical noise
            double mz = (rnd.nextDouble() * 2.0 - 1.0) * magnitude * falloff;
            out.add(new Vec3(p.x + mx, p.y + my, p.z + mz));
        }
        return out;
    }

    /**
     * Apply simple positional noise to a found block/entity position. Returns a
     * new Vec3 representing the noisy position.
     */
    public static Vec3 noisyPosition(Vec3 original, double magnitude, long seed) {
        Random rnd = new Random(seed ^ ((long) original.x * 73856093L) ^ ((long) original.z * 19349663L));
        double mx = (rnd.nextDouble() * 2.0 - 1.0) * magnitude;
        double my = (rnd.nextDouble() * 2.0 - 1.0) * magnitude * 0.5;
        double mz = (rnd.nextDouble() * 2.0 - 1.0) * magnitude;
        return new Vec3(original.x + mx, original.y + my, original.z + mz);
    }

    /**
     * Compute an effective divination range using a logarithmic scaling so that
     * gains at higher levels diminish (e.g., difference between 30 and 50 is
     * small). This is intentionally simple and can be tuned via
     * DivinationConfig.DIVINATION_DISTANCE_MODIFIER.
     */
    public static double effectiveRange(int divLevel) {
        // Use natural log(1 + level) to avoid negative/zero and get a gentle curve
        return DivinationConfig.DIVINATION_DISTANCE_MODIFIER * Math.log(1.0 + Math.max(0, divLevel));
    }
}
