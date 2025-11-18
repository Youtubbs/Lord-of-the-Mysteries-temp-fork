package net.swimmingtuna.lotm.networking.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;
import net.swimmingtuna.lotm.client.DivinationRibbonClient;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Server-to-client packet carrying a polyline (list of Vec3) representing the
 * divination path for a given task. Includes a color and TTL for client-side
 * ribbon rendering.
 */
public class DivinationPathUpdateS2C {

    private final UUID ribbonId;
    private final UUID taskId;
    private final int color;
    private final List<Vec3> polyline;
    private final int ttl;
    private final float baseAlpha;
    private final float skillFactor;
    private final boolean decoy;
    private final float thickness;
    private final double noiseMagnitude;
    private final long noiseSeed;
    private final double randomnessScale;
    private final OwnerTelemetry ownerTelemetry;

    public static final class OwnerTelemetry {
        public static final OwnerTelemetry EMPTY = new OwnerTelemetry(0, 0.0, 0, 0);
        private final int spiritualitySpent;
        private final double maxInterferenceNoise;
        private final int interferenceEvents;
        private final int sampleTicks;

        public OwnerTelemetry(int spiritualitySpent, double maxInterferenceNoise, int interferenceEvents, int sampleTicks) {
            this.spiritualitySpent = Math.max(0, spiritualitySpent);
            this.maxInterferenceNoise = Math.max(0.0, maxInterferenceNoise);
            this.interferenceEvents = Math.max(0, interferenceEvents);
            this.sampleTicks = Math.max(0, sampleTicks);
        }

        public int getSpiritualitySpent() {
            return spiritualitySpent;
        }

        public double getMaxInterferenceNoise() {
            return maxInterferenceNoise;
        }

        public int getInterferenceEvents() {
            return interferenceEvents;
        }

        public int getSampleTicks() {
            return sampleTicks;
        }

        public boolean isEmpty() {
            return spiritualitySpent <= 0 && interferenceEvents <= 0 && maxInterferenceNoise <= 0.0 && sampleTicks <= 0;
        }
    }

    // Default values when caller doesn't provide color/ttl
    private static final int DEFAULT_COLOR = 0x66CCFF;
    private static final int DEFAULT_TTL = 60;
    private static final float DEFAULT_ALPHA = 0.75f;
    private static final float DEFAULT_SKILL = 1.0f;
    private static final boolean DEFAULT_DECOY = false;
    private static final float DEFAULT_THICKNESS = 1.0f;

    /** Full constructor used by server to send data. */
    public DivinationPathUpdateS2C(UUID ribbonId, UUID taskId, int color, List<Vec3> polyline, int ttl, float baseAlpha, float skillFactor, boolean decoy, float thickness, double noiseMagnitude, long noiseSeed, double randomnessScale) {
        this(ribbonId, taskId, color, polyline, ttl, baseAlpha, skillFactor, decoy, thickness, noiseMagnitude, noiseSeed, randomnessScale, OwnerTelemetry.EMPTY);
    }

    /** Full constructor allowing optional telemetry payloads. */
    public DivinationPathUpdateS2C(UUID ribbonId, UUID taskId, int color, List<Vec3> polyline, int ttl, float baseAlpha, float skillFactor, boolean decoy, float thickness, double noiseMagnitude, long noiseSeed, double randomnessScale, OwnerTelemetry telemetry) {
        this.ribbonId = ribbonId;
        this.taskId = taskId;
        this.color = color;
        this.polyline = new ArrayList<>(polyline);
        this.ttl = ttl;
        this.baseAlpha = baseAlpha;
        this.skillFactor = skillFactor;
        this.decoy = decoy;
        this.thickness = thickness;
        this.noiseMagnitude = noiseMagnitude;
        this.noiseSeed = noiseSeed;
        this.randomnessScale = randomnessScale;
        this.ownerTelemetry = telemetry == null ? OwnerTelemetry.EMPTY : telemetry;
    }

    /** Convenience constructor kept for compatibility with existing manager calls. */
    public DivinationPathUpdateS2C(UUID taskId, List<Vec3> polyline) {
        this(taskId, taskId, DEFAULT_COLOR, polyline, DEFAULT_TTL, DEFAULT_ALPHA, DEFAULT_SKILL, DEFAULT_DECOY, DEFAULT_THICKNESS, 0.0, 0L, 1.0);
    }

    /** Convenience constructor for callers that don't need custom ribbon ids or metadata. */
    public DivinationPathUpdateS2C(UUID taskId, int color, List<Vec3> polyline, int ttl, float baseAlpha, float skillFactor) {
        this(taskId, taskId, color, polyline, ttl, baseAlpha, skillFactor, DEFAULT_DECOY, DEFAULT_THICKNESS, 0.0, 0L, 1.0);
    }

    /** Full constructor used by server when no noise metadata is required. */
    public DivinationPathUpdateS2C(UUID ribbonId, UUID taskId, int color, List<Vec3> polyline, int ttl, float baseAlpha, float skillFactor, boolean decoy, float thickness) {
        this(ribbonId, taskId, color, polyline, ttl, baseAlpha, skillFactor, decoy, thickness, 0.0, 0L, 1.0);
    }

    /** Decoder constructor for client side. */
    public DivinationPathUpdateS2C(FriendlyByteBuf buf) {
        this.ribbonId = buf.readUUID();
        this.taskId = buf.readUUID();
        this.color = buf.readInt();
        this.ttl = buf.readInt();
        this.baseAlpha = buf.readFloat();
        this.skillFactor = buf.readFloat();
        this.decoy = buf.readBoolean();
        this.thickness = buf.readFloat();
        this.noiseMagnitude = buf.readDouble();
        this.noiseSeed = buf.readLong();
        this.randomnessScale = buf.readDouble();

        int count = buf.readInt();
        this.polyline = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double x = buf.readDouble();
            double y = buf.readDouble();
            double z = buf.readDouble();
            this.polyline.add(new Vec3(x, y, z));
        }

        boolean hasTelemetry = buf.readBoolean();
        if (hasTelemetry) {
            int spent = buf.readInt();
            double maxNoise = buf.readDouble();
            int events = buf.readInt();
            int samples = buf.readInt();
            this.ownerTelemetry = new OwnerTelemetry(spent, maxNoise, events, samples);
        } else {
            this.ownerTelemetry = OwnerTelemetry.EMPTY;
        }
    }

    /** Encoder for sending. */
    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(this.ribbonId);
        buf.writeUUID(this.taskId);
        buf.writeInt(this.color);
        buf.writeInt(this.ttl);
        buf.writeFloat(this.baseAlpha);
        buf.writeFloat(this.skillFactor);
        buf.writeBoolean(this.decoy);
        buf.writeFloat(this.thickness);
        buf.writeDouble(this.noiseMagnitude);
        buf.writeLong(this.noiseSeed);
        buf.writeDouble(this.randomnessScale);

        buf.writeInt(this.polyline.size());
        for (Vec3 p : this.polyline) {
            buf.writeDouble(p.x);
            buf.writeDouble(p.y);
            buf.writeDouble(p.z);
        }

        boolean hasTelemetry = !this.ownerTelemetry.isEmpty();
        buf.writeBoolean(hasTelemetry);
        if (hasTelemetry) {
            buf.writeInt(this.ownerTelemetry.getSpiritualitySpent());
            buf.writeDouble(this.ownerTelemetry.getMaxInterferenceNoise());
            buf.writeInt(this.ownerTelemetry.getInterferenceEvents());
            buf.writeInt(this.ownerTelemetry.getSampleTicks());
        }
    }

    /** Handle on client: register/update ribbon data for overlay rendering. */
    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            // Store ribbon data in a client-side manager for overlay rendering
            DivinationRibbonClient.addRibbon(this.ribbonId, this.taskId, this.color, this.polyline, this.ttl, this.baseAlpha, this.skillFactor, this.decoy, this.thickness, this.noiseMagnitude, this.noiseSeed, this.randomnessScale);
            if (!this.ownerTelemetry.isEmpty()) {
                DivinationRibbonClient.handleOwnerTelemetry(this.taskId, this.ownerTelemetry);
            }
        });
        ctx.setPacketHandled(true);
    }

    /** Decoder factory required by the network registration builder. */
    public static DivinationPathUpdateS2C decode(FriendlyByteBuf buf) {
        return new DivinationPathUpdateS2C(buf);
    }
}
