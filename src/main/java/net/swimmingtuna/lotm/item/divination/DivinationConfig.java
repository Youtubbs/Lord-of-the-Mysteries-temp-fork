package net.swimmingtuna.lotm.item.divination;

import net.minecraft.util.Mth;

/**
 * Central configuration for divination tuning constants.
 * Edit values here to change behavior; values are static for now but could
 * be made runtime-configurable later.
 */
public final class DivinationConfig {
    private DivinationConfig() {}

    /**
     * Disables all non-essential server networking/ticking so divination visuals can be client-side only.
     * When true, the server skips ribbon/bubble sharing and expensive interference scans.
     * Essentially, only regular divination will work, and the ribbon won't be visible to others. 
     */
    public static boolean CLIENTSIDE_ONLY = false;

    // ===== DEBUG UTILITIES =====
    /** Enables debug divination observers ("divination test" entities). */
    public static boolean DIVINATION_DEBUG = true;
    /** Allows casters to see their own bubble for debugging. Also, will allow spawning of "antidivination test" entities. */
    public static boolean ANTI_DIV_BUBBLE_DEBUG_SELF = true;
    /** Entity type registry id used for divination debug entities (default sheep). */
    public static String DEBUG_DIVINATION_SKILL_ID = "minecraft:sheep";
    /** Divination skill value applied to debug observers. */
    public static int DEBUG_DIVINATION_SKILL_DIVINATION = 20;
    /** Anti-divination strength applied to debug anti bubble entities. */
    public static int DEBUG_ANTIDIVINATION_SKILL_BLOCK_DIVINATION = 20;
    /** Custom-name token that marks debug divination entities. */
    public static String DEBUG_DIVINATION_ENTITY_NAME = "divination test";
    /** Custom-name token that marks debug anti-divination entities. */
    public static String DEBUG_ANTIDIVINATION_ENTITY_NAME = "antidivination test";

    // ===== SERVER: core divination search bounds =====
    /** Maximum search radius (blocks) that any divination query may attempt. */
    public static int MAX_DIVINATION_DISTANCE = 50000;
    /** Highest divination level we expect on the server; drives normalization. */
    public static int MAX_DIVINATION_LEVEL = 40;
    /** Power applied to requested search radius so high skill users expand faster. */
    public static double RANGE_EXPONENT = 1.25;
    /** Coefficient applied when scanning compact block/entities (e.g., chests). */
    public static double BLOCK_ENTITY_RANGE_COEFFICIENT = 10.0;
    /** Coefficient used when targeting sprawling structures/entities. */
    public static double LARGE_TARGET_RANGE_COEFFICIENT = 100.0;

    // ===== SERVER: ribbon generation & networking =====
    /** Scalar converting divination level into ribbon length shown to clients. */
    public static int DIVINATION_DISTANCE_MODIFIER = 30;
    /** Noise multiplier used when creating thread sway for imperfect visions. */
    public static double RIBBON_ACCURACY_MODIFIER = 8.0;
    /** Enables verbose logging for ribbon packets to help profile networking cost. */
    public static boolean DIVINATION_RIBBON_LOGGING = false;
    /** Master toggle for the adaptive burst/idle cadence logic. */
    public static boolean SPIRIT_VISION_RIBBON_BURSTING = true;
    /** Idle interval (ticks) between ribbon recomputations when nobody is nearby. */
    public static int SPIRIT_VISION_RIBBON_IDLE_INTERVAL_TICKS = 100;
    /** Idle interval (ticks) for owner packets once they fall back to low-cadence mode. */
    public static int RIBBON_OWNER_IDLE_INTERVAL_TICKS = 40;
    /** Duration (ticks) that a burst session remains in fast mode after a line test passes. */
    public static int SPIRIT_VISION_RIBBON_BURST_DURATION_TICKS = 100;
    /** Keeps owner packets in sync during bursts while allowing short throttling otherwise. */
    public static int SPIRIT_VISION_RIBBON_OWNER_INTERVAL_TICKS = 2;
    /** Cadence (ticks) for remote casters who meet the high-divination watcher test. */
    public static int SPIRIT_VISION_RIBBON_OBSERVER_INTERVAL_TICKS = 5;
    /** Cadence (ticks) for Spirit Vision spectators inside the share radius. */
    public static int SPIRIT_VISION_RIBBON_SPECTATOR_INTERVAL_TICKS = 8;
    /** Whether observers can receive down-sampled polylines while idle. */
    public static boolean SPIRIT_VISION_RIBBON_LOD_ENABLED = true;
    /** Minimum number of points required before LOD removal kicks in. */
    public static int SPIRIT_VISION_RIBBON_LOD_MIN_POINTS = 6;
    /** Stride applied when dropping intermediate polyline nodes for distant observers. */
    public static int SPIRIT_VISION_RIBBON_LOD_STRIDE = 2;
    /** How long a successful line test stays valid (ticks) before recalculation. */
    public static int SPIRIT_VISION_LINE_TEST_TTL_TICKS = 100;
    /** Distance (blocks) observers or ribbon endpoints can move before forcing a retest. */
    public static double SPIRIT_VISION_LINE_TEST_MOVEMENT_TOLERANCE = 3.0;

    // ===== SERVER: Spirit Vision spirituality drain =====
    /** Base spirituality drained per-second when Spirit Vision is toggled on. */
    public static double SPIRIT_VISION_BASE_DRAIN_PER_SECOND = 1.0;
    /** Divisor used for the ramp component; lower values ramp drain faster. */
    public static double SPIRIT_VISION_DRAIN_RAMP_DIVISOR = 3.0;
    /** Passive decay applied to the elapsed counter when Spirit Vision is off. */
    public static double SPIRIT_VISION_ELAPSED_DECAY_PER_SECOND = 2.0;
    /** Upper bound on the elapsed counter to prevent runaway drain costs. */
    public static double SPIRIT_VISION_MAX_ELAPSED_SECONDS = 50.0;
    /** Sequences below this value ignore the spiritual drain system entirely. */
    public static int SPIRIT_VISION_SEQUENCE_EXEMPT_THRESHOLD = 6;
    /** Divination level beyond which drain is disabled regardless of sequence. */
    public static int SPIRIT_VISION_DIVINATION_EXEMPT_LEVEL = 7;

    // ===== SERVER: corruption & background upkeep =====
    /** Enables corruption gain when low-sequence observers stare at higher ones. */
    public static boolean SPIRIT_VISION_CORRUPTION_ENABLED = true;
    /** Automatically turns Spirit Vision off if the corruption strain threshold is exceeded. */
    public static boolean SPIRIT_VISION_CORRUPTION_AUTO_DISABLE = true;
    /** Minimum sequence delta required before observation inflicts corruption. */
    public static int SPIRIT_VISION_CORRUPTION_SEQUENCE_DELTA = 3;
    /** Base corruption points gained per second of illicit observation. */
    public static double SPIRIT_VISION_CORRUPTION_RATE_PER_SECOND = 0.25;
    /** Additional corruption gained per sequence step beyond the delta gate. */
    public static double SPIRIT_VISION_CORRUPTION_RATE_PER_SEQUENCE = 0.15;
    /** Strain added per second of forbidden observation before scaling. */
    public static double SPIRIT_VISION_CORRUPTION_STRAIN_PER_SECOND = 1.0;
    /** Natural decay applied to corruption strain when not observing anyone. */
    public static double SPIRIT_VISION_CORRUPTION_STRAIN_DECAY_PER_SECOND = 3.0;
    /** Amount of accumulated strain that forces an automatic shutdown. */
    public static double SPIRIT_VISION_CORRUPTION_STRAIN_THRESHOLD = 10.0;
    /** Early warning threshold that triggers the "strain rising" chat hint. */
    public static double SPIRIT_VISION_CORRUPTION_WARNING_THRESHOLD = 4.0;
    /** Lockout applied (in ticks) after corruption overwhelms the caster. */
    public static int SPIRIT_VISION_CORRUPTION_LOCKOUT_TICKS = 20 * 20;
    /** Keeps Spirit Vision subscriptions alive even when the player toggles it off. */
    public static boolean SPIRIT_VISION_BACKGROUND_UPDATES = true;
    /** Toggles the ambient particle threads spawned while channeling. */
    public static boolean SPIRIT_VISION_CHANNEL_PARTICLES = false;
    /** Enables the new cadence + LOD optimizations for ribbon networking. */
    public static boolean SPIRIT_VISION_RIBBON_OPTIMIZATIONS = true;

    // ===== SERVER: ribbon noise lookup tables =====
    // Sway magnitudes (in blocks) for 10 divination accuracy tiers. Index 0 = lowest divination, 9 = highest divination.
    public static double[] DIVINATION_SWAY_LEVELS = new double[]{
        3.2, 2.4, 1.8, 1.4, 1.08, 0.82, 0.58, 0.36, 0.2, 0.075
    };

    // Visual randomness scaling for 10 divination tiers. Lower values yield straighter ribbons at higher divination.
    public static double[] DIVINATION_RANDOMNESS_LEVELS = new double[]{
        0.55, 0.46, 0.38, 0.31, 0.24, 0.18, 0.12, 0.08, 0.048, 0.02
    };

    // ===== SERVER: particle + channel visuals =====
    // Offset (in blocks) from the caster's head before the lead ribbon originates.
    public static double RIBBON_START_OFFSET_BLOCKS = 0.85;

    // Radius (blocks) around the searching player in which particle ribbons are spawned
    public static int RIBBON_SPAWN_RADIUS_BASE = 12;

    // ===== SERVER: anti-divination bubble visuals =====
    /** Exponent applied to anti-divination when computing bubble radius. */
    public static double ANTI_DIV_BUBBLE_RADIUS_EXPONENT = 1.25;
    /** Base amount added (in blocks) before taking the ceiling for radius. */
    public static double ANTI_DIV_BUBBLE_RADIUS_BASE_ADD = 3.0;
    /** Minimum radius allowed when players override their bubble size. */
    public static double ANTI_DIV_BUBBLE_MIN_RADIUS = 2.0;
    /** Multiplier used when converting divination into bubble detection range. */
    public static double ANTI_DIV_BUBBLE_DETECTION_MULTIPLIER = 3.0;
    /** Exponent applied to divination skill for detection reach. */
    public static double ANTI_DIV_BUBBLE_DETECTION_EXPONENT = 1.3;
    /** Flat range bonus added after exponentiation for detection reach. */
    public static double ANTI_DIV_BUBBLE_DETECTION_BASE_ADD = 10.0;
    /** Minimum range (in blocks) a watcher can ever detect an anti-divination bubble from. */
    public static double ANTI_DIV_BUBBLE_MIN_DETECTION_RANGE = 4.0;
    /** Ratio of divination-to-anti required to perceive a hidden bubble. */
    public static double ANTI_DIV_BUBBLE_HIDDEN_VISIBILITY_RATIO = 0.6;
    /** Divination vs anti-div skill ratio below this is a total failure (100% damage). */
    public static double DIVINATION_DEFENSE_RATIO_FAIL_FULL = 0.6;
    /** Ratio lower bound for partial failure (50% damage, still fails). */
    public static double DIVINATION_DEFENSE_RATIO_FAIL_PARTIAL = 0.8;
    /** Ratio lower bound for bloody success (50% damage, succeeds). */
    public static double DIVINATION_DEFENSE_RATIO_SUCCESS = 1.0;
    /** Ratio above which retaliation only reports the breach coordinates. */
    public static double DIVINATION_DEFENSE_RATIO_REVEAL = 1.3;
    /** Minimum divination-to-anti ratio required before sharing coordinates. */
    public static double DIVINATION_COORD_ANNOUNCE_RATIO = 1.3;
    /** Base damage potential when divining a player directly. */
    public static double DIVINATION_DIRECT_DAMAGE_POTENTIAL = 24.0;
    /** Base corruption returned when divining a player directly. */
    public static double DIVINATION_DIRECT_CORRUPTION_POTENTIAL = 30.0;
    /** Base "mental" feedback used for potion/effect scaling when direct-divining. */
    public static double DIVINATION_DIRECT_MENTAL_DAMAGE = 10.0;
    /** Bubble backlash damage potential (3/4 of direct divination retaliation). */
    public static double DIVINATION_BUBBLE_DAMAGE_POTENTIAL = DIVINATION_DIRECT_DAMAGE_POTENTIAL * 0.75;
    /** Bubble backlash corruption potential (3/4 of direct divination retaliation). */
    public static double DIVINATION_BUBBLE_CORRUPTION_POTENTIAL = DIVINATION_DIRECT_CORRUPTION_POTENTIAL * 0.75;
    /** Bubble backlash mental payload (3/4 of direct divination retaliation). */
    public static double DIVINATION_BUBBLE_MENTAL_DAMAGE = DIVINATION_DIRECT_MENTAL_DAMAGE * 0.75;
    /** Minimum confusion duration applied by retaliation effects (ticks). */
    public static int DIVINATION_RETALIATION_CONFUSION_MIN_TICKS = 60;
    /** Maximum confusion duration applied by retaliation effects (ticks). */
    public static int DIVINATION_RETALIATION_CONFUSION_MAX_TICKS = 220;
    /** Movement-slow duration bounds for retaliation (ticks). */
    public static int DIVINATION_RETALIATION_SLOW_MIN_TICKS = 50;
    public static int DIVINATION_RETALIATION_SLOW_MAX_TICKS = 180;
    /** Weakness duration bounds for retaliation (ticks). */
    public static int DIVINATION_RETALIATION_WEAKNESS_MIN_TICKS = 40;
    public static int DIVINATION_RETALIATION_WEAKNESS_MAX_TICKS = 160;
    /** Blindness duration applied on severe retaliation (ticks). */
    public static int DIVINATION_RETALIATION_BLINDNESS_TICKS = 80;
    /** Duration (ticks) for the sustained retaliation backlash applied by bubbles. */
    public static int DIVINATION_RETALIATION_DOT_DURATION_TICKS = 120;
    /** Base damage-per-tick inflicted by the sustained backlash. */
    public static double DIVINATION_RETALIATION_DOT_BASE_DAMAGE_PER_TICK = 0.35;
    /** Extra per-tick damage granted per sequence tier the defender outranks the diviner. */
    public static double DIVINATION_RETALIATION_DOT_DAMAGE_PER_SEQUENCE = 0.25;
    /** Cap applied to the per-tick backlash damage. */
    public static double DIVINATION_RETALIATION_DOT_MAX_DAMAGE_PER_TICK = 4.0;
    /** Corruption applied each tick while the backlash persists. */
    public static double DIVINATION_RETALIATION_DOT_CORRUPTION_PER_TICK = 0.4;
    /** Interval (ticks) between confusion refresh pulses while backlash persists. */
    public static int DIVINATION_RETALIATION_DOT_CONFUSION_REFRESH_TICKS = 40;
    /** Minimum position delta (blocks) before re-broadcasting. */
    public static double ANTI_DIV_BUBBLE_MIN_POSITION_DELTA = 1.0;
    /** Minimum ticks between successive broadcasts from the same owner. */
    public static int ANTI_DIV_BUBBLE_MIN_UPDATE_TICKS = 10;
    /** Client-side TTL for cached bubble data to guard stale entries. */
    public static int ANTI_DIV_BUBBLE_CLIENT_TTL_TICKS = 200;

    // How often (in ticks) to run the more expensive interference scan
    public static int INTERFERENCE_SCAN_TICKS = 40;

    // ===== SERVER: channeling + guidance behaviour =====
    public static int CHANNEL_REEVALUATE_INTERVAL_TICKS = 600; // 30 seconds
    public static double CHANNEL_SPIRITUALITY_COST_FACTOR = 0.015; // cost per block per reevaluation
    public static int CHANNEL_SPIRITUALITY_MIN_COST = 1;
    // Channeling upkeep
    public static double CHANNELING_SPIRITUALITY_COST_PER_BLOCK = 0.0006; // cost per block per tick while channeling
    public static int CHANNELING_SPIRITUALITY_MIN_COST = 3;
    public static int CHANNELING_SPIRITUALITY_MAX_COST = 1000;
    public static int CHANNELING_RIBBON_REFRESH_TICKS = 40;
    public static double CHANNELING_RIBBON_RANGE_FACTOR = 0.08; // fraction of search radius shown as ribbon length
    public static double CHANNELING_RIBBON_MAX_LENGTH = 18.0;
    public static double CHANNEL_THREAD_PULSE_MIN_BRIGHTNESS = 0.35;
    public static double CHANNEL_THREAD_PULSE_MAX_BRIGHTNESS = 0.95;
    public static double CHANNEL_THREAD_PULSE_FAST_SPEED = 0.38;
    public static double CHANNEL_THREAD_PULSE_SLOW_SPEED = 0.12;

    // ===== SERVER: block divination scan progression =====
    public static double BLOCK_PRISM_MIN_LAYERS_PER_SECOND = 1.0; // slowest scan rate at very low divination
    public static double BLOCK_PRISM_MAX_LAYERS_PER_SECOND = 15.0; // effective cap before unlimited kicks in

    // ===== SERVER: interference + observer sharing =====
    public static int INTERFERENCE_RADIUS_BLOCKS = 20;
    public static int PATH_RIBBON_TTL = 120;
    public static int RESULT_TTL = 60;
    public static double SPIRIT_VISION_SHARE_RADIUS = 96.0;

    // Coordinate accuracy thresholds
    public static int COORD_FULL_PRECISION_LEVEL = 20;
    public static int DECOY_PURGE_LEVEL = 7;
    public static double COORD_NOISE_MAX = 24.0;
    public static double COORD_NOISE_MIN = 6.0;
    /** When false, direct-player divinations report obfuscated coordinates instead of the exact location. */
    public static boolean REPORT_ACCURATE_COORDS = false;
    /** Minimum horizontal offset (in blocks) applied when accurate coords are disabled. */
    public static double DIRECT_PLAYER_OFFSET_MIN_BLOCKS = 50.0;
    /** Additional random offset range (in blocks) applied beyond the minimum. */
    public static double DIRECT_PLAYER_OFFSET_VARIANCE_BLOCKS = 100.0;

    // Submission cost tuning
    public static double SUBMIT_COST_DISTANCE_FACTOR = 0.45;
    public static double SUBMIT_COST_DISTANCE_EXPONENT = 0.6;
    public static int SUBMIT_COST_MIN = 20;
    public static int SUBMIT_COST_MAX = 1200;
    public static double SUBMIT_MULTIPLIER_FOCUS = 1.0;
    public static double SUBMIT_MULTIPLIER_NON_FOCUS = 1.6;
    public static double SUBMIT_MULTIPLIER_EMPTY = 2.25;

    // Minimum channel upkeep by focus tier
    public static int CHANNEL_MIN_COST_FOCUS = 2;
    public static int CHANNEL_MIN_COST_NON_FOCUS = 4;
    public static int CHANNEL_MIN_COST_EMPTY = 6;

    public static double sampleLevel(double[] values, double normalizedSkill) {
        if (values == null || values.length == 0) return 0.0;
        if (values.length == 1) return values[0];
        double clamped = Mth.clamp(normalizedSkill, 0.0, 1.0);
        double scaled = clamped * (values.length - 1);
        int lower = Mth.floor(scaled);
        int upper = Math.min(values.length - 1, lower + 1);
        double t = scaled - lower;
        return Mth.lerp(t, values[lower], values[upper]);
    }

    public static double getSwayMagnitude(double normalizedSkill) {
        return sampleLevel(DIVINATION_SWAY_LEVELS, normalizedSkill);
    }

    public static double getRandomnessMagnitude(double normalizedSkill) {
        return sampleLevel(DIVINATION_RANDOMNESS_LEVELS, normalizedSkill);
    }
}
