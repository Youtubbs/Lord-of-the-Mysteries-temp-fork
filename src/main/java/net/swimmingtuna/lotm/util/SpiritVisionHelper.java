package net.swimmingtuna.lotm.util;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.nbt.CompoundTag;
import net.swimmingtuna.lotm.caps.BeyonderHolderAttacher;
import net.swimmingtuna.lotm.item.divination.DivinationConfig;
import net.swimmingtuna.lotm.item.divination.task.DivinationTaskManager;
import net.swimmingtuna.lotm.networking.LOTMNetworkHandler;
import net.swimmingtuna.lotm.networking.packet.SpiritVisionStateS2C;

/**
 * Central helper for syncing and mutating Spirit Vision state.
 */
public final class SpiritVisionHelper {
    private SpiritVisionHelper() {}

    public static final String DATA_KEY = "spiritVision";
    private static final String LEGACY_DRAIN_TICK_KEY = "spiritVisionDrainTick";
    public static final String ELAPSED_SECONDS_KEY = "spiritVisionElapsedSeconds";
    public static final String DRAIN_ACCUM_KEY = "spiritVisionDrainAccum";
    private static final String CORRUPTION_STRAIN_KEY = "spiritVisionCorruptionStrain";
    private static final String CORRUPTION_LOCKOUT_KEY = "spiritVisionCorruptionLockout";
    private static final String CORRUPTION_WARNED_KEY = "spiritVisionCorruptionWarned";
    private static final String SUBSCRIPTION_KEY = "spiritVisionSubscribed";

    public static boolean isActive(Entity entity) {
        return entity.getPersistentData().getBoolean(DATA_KEY);
    }

    public static void toggle(ServerPlayer player) {
        ensureInitialized(player);
        CompoundTag tag = player.getPersistentData();
        if (!isActive(player) && tag.getInt(CORRUPTION_LOCKOUT_KEY) > 0) {
            int seconds = Math.max(1, tag.getInt(CORRUPTION_LOCKOUT_KEY) / 20);
            player.sendSystemMessage(Component.translatable("message.lotm.spirit_vision.cooldown", seconds));
            syncState(player, false);
            return;
        }
        setActive(player, !isActive(player));
    }

    public static void setActive(ServerPlayer player, boolean active) {
        CompoundTag tag = player.getPersistentData();
        boolean current = tag.getBoolean(DATA_KEY);
        if (current == active) {
            syncState(player, active);
            return;
        }
        tag.putBoolean(DATA_KEY, active);
        if (active) {
            tag.putBoolean(SUBSCRIPTION_KEY, true);
            DivinationTaskManager.instance().registerSpiritVision(player);
        } else if (!DivinationConfig.SPIRIT_VISION_BACKGROUND_UPDATES) {
            DivinationTaskManager.instance().unregisterSpiritVision(player.getUUID());
        }
        syncState(player, active);
        sendToggleMessage(player, active);
    }

    public static void ensureInitialized(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        if (!tag.contains(DATA_KEY)) {
            tag.putBoolean(DATA_KEY, false);
        }
        if (tag.contains(LEGACY_DRAIN_TICK_KEY)) {
            double legacy = tag.getDouble(LEGACY_DRAIN_TICK_KEY);
            tag.remove(LEGACY_DRAIN_TICK_KEY);
            tag.putDouble(ELAPSED_SECONDS_KEY, legacy);
        }
        if (!tag.contains(ELAPSED_SECONDS_KEY)) {
            tag.putDouble(ELAPSED_SECONDS_KEY, 0.0);
        }
        if (!tag.contains(DRAIN_ACCUM_KEY)) {
            tag.putDouble(DRAIN_ACCUM_KEY, 0.0);
        }
        if (!tag.contains(SUBSCRIPTION_KEY)) {
            tag.putBoolean(SUBSCRIPTION_KEY, false);
        }
        if (!tag.contains(CORRUPTION_STRAIN_KEY)) {
            tag.putDouble(CORRUPTION_STRAIN_KEY, 0.0);
        }
        if (!tag.contains(CORRUPTION_LOCKOUT_KEY)) {
            tag.putInt(CORRUPTION_LOCKOUT_KEY, 0);
        }
        if (!tag.contains(CORRUPTION_WARNED_KEY)) {
            tag.putBoolean(CORRUPTION_WARNED_KEY, false);
        }
        if (DivinationConfig.SPIRIT_VISION_BACKGROUND_UPDATES && isSubscribed(player)) {
            DivinationTaskManager.instance().registerSpiritVision(player);
        } else if (isActive(player)) {
            DivinationTaskManager.instance().registerSpiritVision(player);
        }
        syncState(player, tag.getBoolean(DATA_KEY));
    }

    public static void tickSpirituality(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        double elapsed = tag.getDouble(ELAPSED_SECONDS_KEY);
        double accumulator = tag.getDouble(DRAIN_ACCUM_KEY);
        tickCorruptionState(player, tag);

        if (!isActive(player)) {
            if (elapsed > 0) {
                double decayPerTick = DivinationConfig.SPIRIT_VISION_ELAPSED_DECAY_PER_SECOND / 20.0;
                if (decayPerTick > 0) {
                    double newElapsed = Math.max(0.0, elapsed - decayPerTick);
                    if (newElapsed != elapsed) {
                        tag.putDouble(ELAPSED_SECONDS_KEY, newElapsed);
                    }
                }
            }
            return;
        }

        double increment = 1.0 / 20.0;
        double maxElapsed = Math.max(0.0, DivinationConfig.SPIRIT_VISION_MAX_ELAPSED_SECONDS);
        elapsed = Math.min(maxElapsed, elapsed + increment);
        tag.putDouble(ELAPSED_SECONDS_KEY, elapsed);

        if (isDrainExempt(player)) {
            return;
        }

        double rampDivisor = DivinationConfig.SPIRIT_VISION_DRAIN_RAMP_DIVISOR;
        double rampComponent = rampDivisor == 0 ? 0.0 : elapsed / rampDivisor;
        double drainPerSecond = Math.max(0.0, DivinationConfig.SPIRIT_VISION_BASE_DRAIN_PER_SECOND + rampComponent);
        double drainPerTick = drainPerSecond / 20.0;
        accumulator += drainPerTick;

        int drainWhole = (int) Math.floor(accumulator);
        if (drainWhole > 0) {
            BeyonderUtil.useSpirituality(player, drainWhole);
            accumulator -= drainWhole;
        }

        tag.putDouble(DRAIN_ACCUM_KEY, accumulator);
    }

    private static void tickCorruptionState(ServerPlayer player, CompoundTag tag) {
        if (!DivinationConfig.SPIRIT_VISION_CORRUPTION_ENABLED) {
            return;
        }

        int lockout = tag.getInt(CORRUPTION_LOCKOUT_KEY);
        if (lockout > 0) {
            lockout--;
            tag.putInt(CORRUPTION_LOCKOUT_KEY, Math.max(0, lockout));
            if (lockout == 0) {
                player.sendSystemMessage(Component.translatable("message.lotm.spirit_vision.cooldown_over"));
            }
        }

        double strain = tag.getDouble(CORRUPTION_STRAIN_KEY);
        if (strain > 0) {
            double decayPerTick = DivinationConfig.SPIRIT_VISION_CORRUPTION_STRAIN_DECAY_PER_SECOND / 20.0;
            if (decayPerTick > 0) {
                strain = Math.max(0.0, strain - decayPerTick);
                tag.putDouble(CORRUPTION_STRAIN_KEY, strain);
                if (strain < DivinationConfig.SPIRIT_VISION_CORRUPTION_WARNING_THRESHOLD * 0.5f) {
                    tag.putBoolean(CORRUPTION_WARNED_KEY, false);
                }
            }
        }
    }

    private static boolean isDrainExempt(ServerPlayer player) {
        var holder = BeyonderHolderAttacher.getHolderUnwrap(player);
        int sequence = holder != null ? holder.getSequence() : -1;
        if (sequence >= 0 && sequence < DivinationConfig.SPIRIT_VISION_SEQUENCE_EXEMPT_THRESHOLD) {
            return true;
        }
        return BeyonderUtil.getDivination(player) > DivinationConfig.SPIRIT_VISION_DIVINATION_EXEMPT_LEVEL;
    }

    public static void handleObservation(ServerPlayer owner, ServerPlayer observer, double observedSeconds) {
        if (!DivinationConfig.SPIRIT_VISION_CORRUPTION_ENABLED) {
            return;
        }
        if (owner == null || observer == null || owner == observer) {
            return;
        }
        if (!isActive(observer)) {
            return;
        }
        if (BeyonderUtil.areAllies(owner, observer)) {
            return;
        }

        var ownerHolder = BeyonderHolderAttacher.getHolderUnwrap(owner);
        var observerHolder = BeyonderHolderAttacher.getHolderUnwrap(observer);
        if (ownerHolder == null || observerHolder == null) {
            return;
        }

        int ownerSequence = ownerHolder.getSequence();
        int observerSequence = observerHolder.getSequence();
        if (ownerSequence < 0 || observerSequence < 0) {
            return;
        }

        int delta = observerSequence - ownerSequence;
        if (delta < DivinationConfig.SPIRIT_VISION_CORRUPTION_SEQUENCE_DELTA) {
            return;
        }

        double seconds = Math.max(0.0, observedSeconds);
        if (seconds <= 0.0) {
            return;
        }

        double ratePerSecond = DivinationConfig.SPIRIT_VISION_CORRUPTION_RATE_PER_SECOND
            + (delta * DivinationConfig.SPIRIT_VISION_CORRUPTION_RATE_PER_SEQUENCE);
        double corruptionGain = Math.max(0.0, ratePerSecond * seconds);
        if (corruptionGain <= 0.0) {
            return;
        }

        CompoundTag tag = observer.getPersistentData();
        double newCorruption = tag.getDouble("corruption") + corruptionGain;
        tag.putDouble("corruption", newCorruption);

        double strainGain = (DivinationConfig.SPIRIT_VISION_CORRUPTION_STRAIN_PER_SECOND + delta * 0.25) * seconds;
        double strain = tag.getDouble(CORRUPTION_STRAIN_KEY) + strainGain;
        tag.putDouble(CORRUPTION_STRAIN_KEY, strain);

        if (!tag.getBoolean(CORRUPTION_WARNED_KEY) && strain >= DivinationConfig.SPIRIT_VISION_CORRUPTION_WARNING_THRESHOLD) {
            tag.putBoolean(CORRUPTION_WARNED_KEY, true);
            observer.sendSystemMessage(Component.translatable("message.lotm.spirit_vision.strain_warning"));
        }

        if (DivinationConfig.SPIRIT_VISION_CORRUPTION_AUTO_DISABLE && strain >= DivinationConfig.SPIRIT_VISION_CORRUPTION_STRAIN_THRESHOLD) {
            forceDisableDueToCorruption(observer);
        }
    }

    private static void forceDisableDueToCorruption(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        int lockout = Math.max(tag.getInt(CORRUPTION_LOCKOUT_KEY), DivinationConfig.SPIRIT_VISION_CORRUPTION_LOCKOUT_TICKS);
        tag.putInt(CORRUPTION_LOCKOUT_KEY, lockout);
        tag.putDouble(CORRUPTION_STRAIN_KEY, 0.0);
        tag.putBoolean(CORRUPTION_WARNED_KEY, false);
        if (isActive(player)) {
            setActive(player, false);
        } else {
            syncState(player, false);
        }
        player.sendSystemMessage(Component.translatable("message.lotm.spirit_vision.overwhelmed"));
    }

    public static void syncState(ServerPlayer player) {
        syncState(player, isActive(player));
    }

    private static void syncState(ServerPlayer player, boolean active) {
        LOTMNetworkHandler.sendToPlayer(new SpiritVisionStateS2C(active), player);
    }

    private static void sendToggleMessage(ServerPlayer player, boolean active) {
        Component message = Component.translatable(active
                ? "message.lotm.spirit_vision.enabled"
                : "message.lotm.spirit_vision.disabled");
        player.sendSystemMessage(message);
    }

    public static boolean isActive(LivingEntity living) {
        return isActive((Entity) living);
    }

    public static boolean isSubscribed(Entity entity) {
        return entity.getPersistentData().getBoolean(SUBSCRIPTION_KEY);
    }

    public static void refreshSubscription(ServerPlayer player) {
        if (DivinationConfig.SPIRIT_VISION_BACKGROUND_UPDATES && isSubscribed(player)) {
            DivinationTaskManager.instance().registerSpiritVision(player);
        } else if (isActive(player)) {
            DivinationTaskManager.instance().registerSpiritVision(player);
        }
    }

    public static void handleLogout(ServerPlayer player) {
        DivinationTaskManager.instance().unregisterSpiritVision(player.getUUID());
    }
}
