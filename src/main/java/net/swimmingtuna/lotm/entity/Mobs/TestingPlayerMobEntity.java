package net.swimmingtuna.lotm.entity.Mobs;

import com.mojang.authlib.GameProfile;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.swimmingtuna.lotm.entity.testing.TestingPlayerRegistry;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Shared functionality for the debug tester mobs that mirror fake players.
 */
public abstract class TestingPlayerMobEntity extends PlayerMobEntity {

    @Nullable
    private FakePlayer proxyPlayer;

    protected TestingPlayerMobEntity(EntityType<? extends PlayerMobEntity> type, Level level) {
        super((EntityType<PlayerMobEntity>) type, level);
        this.setPersistenceRequired();
    }

    @Override
    protected void registerGoals() {
        // Tester entities do not need AI behaviour.
    }

    @Override
    public void checkDespawn() {
        // testers should never despawn naturally
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            updateDebugName();
            ensureProxy();
            if (proxyPlayer != null) {
                syncProxyWithEntity();
                refreshProxyStats(proxyPlayer);
                tickTesterServer(proxyPlayer);
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (!level().isClientSide()) {
            cleanupProxy();
        }
    }

    private void ensureProxy() {
        if (proxyPlayer == null && level() instanceof ServerLevel serverLevel) {
            GameProfile profile = new GameProfile(generateProfileId(), generateProfileName());
            proxyPlayer = FakePlayerFactory.get(serverLevel, profile);
            proxyPlayer.setCustomName(Component.literal(debugEntityName()));
            proxyPlayer.setCustomNameVisible(false);
            proxyPlayer.setYBodyRot(this.getYRot());
            TestingPlayerRegistry.register(proxyPlayer);
            configureProxyStats(proxyPlayer);
        }
    }

    private UUID generateProfileId() {
        String seed = "lotm:test:" + profileKey() + ":" + getUUID();
        return UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8));
    }

    private String generateProfileName() {
        String base = profileKey();
        if (base.length() > 16) {
            return base.substring(0, 16);
        }
        return base;
    }

    private void updateDebugName() {
        Component desired = Component.literal(debugEntityName());
        if (!desired.equals(getCustomName())) {
            setCustomName(desired);
        }
        setCustomNameVisible(true);
    }

    private void syncProxyWithEntity() {
        if (proxyPlayer == null) {
            return;
        }
        Vec3 position = position();
        proxyPlayer.absMoveTo(position.x, position.y, position.z, getYRot(), getXRot());
        proxyPlayer.setDeltaMovement(Vec3.ZERO);
        proxyPlayer.setYBodyRot(getYRot());
        proxyPlayer.setXRot(getXRot());
        proxyPlayer.setHealth(proxyPlayer.getMaxHealth());
    }

    private void cleanupProxy() {
        if (proxyPlayer != null) {
            TestingPlayerRegistry.unregister(proxyPlayer.getUUID());
            proxyPlayer = null;
        }
    }

    protected @Nullable FakePlayer getProxyPlayer() {
        return proxyPlayer;
    }

    protected void refreshProxyStats(FakePlayer proxyPlayer) {
        // subclasses can ensure their capability setup stays applied
    }

    protected abstract void configureProxyStats(FakePlayer proxyPlayer);

    protected abstract void tickTesterServer(FakePlayer proxyPlayer);

    protected abstract String debugEntityName();

    protected abstract String profileKey();
}
