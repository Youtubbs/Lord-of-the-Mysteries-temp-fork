package net.swimmingtuna.lotm.entity.Mobs;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.registries.ForgeRegistries;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.caps.BeyonderHolder;
import net.swimmingtuna.lotm.caps.BeyonderHolderAttacher;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.item.divination.DivinationChannelMode;
import net.swimmingtuna.lotm.item.divination.DivinationConfig;
import net.swimmingtuna.lotm.item.divination.DivinationQuery;
import net.swimmingtuna.lotm.item.divination.DivinationTargetType;
import net.swimmingtuna.lotm.item.OtherItems.Astrolabe;
import net.swimmingtuna.lotm.item.divination.task.DivinationTaskManager;
import net.swimmingtuna.lotm.item.divination.task.DivinationTaskManager.TaskResultSummary;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class DivinationTestEntity extends TestingPlayerMobEntity {

    private static final double MOVE_SPEED = 1.05;
    private static final int REPATH_INTERVAL_TICKS = 15;
    private static final int MOVE_TIMEOUT_TICKS = 240;
    private static final int SUCCESS_IDLE_TICKS = 40;

    private int retryCooldown = 0;
    private int repathCooldown = 0;
    private int moveTimeoutTicks = 0;
    private int postSuccessCooldown = 0;
    private int trackedEntityId = -1;
    @Nullable
    private Vec3 currentMoveTarget = null;

    public DivinationTestEntity(EntityType<? extends PlayerMobEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void configureProxyStats(FakePlayer proxyPlayer) {
        BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(proxyPlayer);
        BeyonderClass pathway = BeyonderClassInit.APPRENTICE.get();
        holder.setPathwayAndSequence(pathway, 4);
        holder.setDivination(DivinationConfig.DEBUG_DIVINATION_SKILL_DIVINATION);
        holder.setAntiDivination(0);
        holder.setSpirituality(holder.getMaxSpirituality());
        proxyPlayer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.ASTROLABE.get()));
    }

    @Override
    protected void refreshProxyStats(FakePlayer proxyPlayer) {
        BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(proxyPlayer);
        BeyonderClass pathway = BeyonderClassInit.APPRENTICE.get();
        if (!holder.currentClassMatches(pathway) || holder.getSequence() != 4) {
            holder.setPathwayAndSequence(pathway, 4);
        }
        holder.setDivination(DivinationConfig.DEBUG_DIVINATION_SKILL_DIVINATION);
        holder.setAntiDivination(0);
        holder.setSpirituality(holder.getMaxSpirituality());
        if (proxyPlayer.getMainHandItem().isEmpty() || proxyPlayer.getMainHandItem().getItem() != ItemInit.ASTROLABE.get()) {
            proxyPlayer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.ASTROLABE.get()));
        }
    }

    @Override
    protected void tickTesterServer(FakePlayer proxyPlayer) {
        BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(proxyPlayer);
        holder.setSpirituality(holder.getMaxSpirituality());
        if (retryCooldown > 0) {
            retryCooldown--;
        }
        if (postSuccessCooldown > 0) {
            postSuccessCooldown--;
        }

        updateResultTracking(proxyPlayer);
        tickMovementController();

        UUID proxyId = proxyPlayer.getUUID();
        boolean hasTask = DivinationTaskManager.get().hasActiveTask(proxyId);
        if (!hasTask && retryCooldown == 0 && postSuccessCooldown == 0 && currentMoveTarget == null) {
            tryStartDivination(proxyPlayer, holder);
        }
    }

    private void updateResultTracking(FakePlayer proxyPlayer) {
        TaskResultSummary summary = DivinationTaskManager.get().consumeResult(proxyPlayer.getUUID());
        if (summary == null) {
            return;
        }
        if (summary.succeeded() && summary.resolvedPosition() != null) {
            currentMoveTarget = summary.resolvedPosition();
            trackedEntityId = summary.outlineEntityId();
            repathCooldown = 0;
            moveTimeoutTicks = MOVE_TIMEOUT_TICKS;
            postSuccessCooldown = SUCCESS_IDLE_TICKS;
            issueNavigation();
        } else {
            stopMovement();
        }
    }

    private void tickMovementController() {
        if (currentMoveTarget == null || level().isClientSide()) {
            return;
        }
        if (trackedEntityId != -1 && level() instanceof ServerLevel serverLevel) {
            Entity tracked = serverLevel.getEntity(trackedEntityId);
            if (tracked != null && tracked.isAlive()) {
                currentMoveTarget = tracked.position();
                moveTimeoutTicks = MOVE_TIMEOUT_TICKS;
            } else {
                trackedEntityId = -1;
            }
        }
        if (moveTimeoutTicks > 0) {
            moveTimeoutTicks--;
        } else {
            stopMovement();
            return;
        }
        double distanceSq = position().distanceToSqr(currentMoveTarget);
        if (distanceSq <= 1.5) {
            stopMovement();
            return;
        }
        if (repathCooldown > 0) {
            repathCooldown--;
        }
        if (repathCooldown <= 0) {
            issueNavigation();
        }
    }

    private void issueNavigation() {
        if (currentMoveTarget == null) {
            return;
        }
    repathCooldown = REPATH_INTERVAL_TICKS;
        getNavigation().moveTo(currentMoveTarget.x, currentMoveTarget.y, currentMoveTarget.z, MOVE_SPEED);
    }

    private void stopMovement() {
        currentMoveTarget = null;
        trackedEntityId = -1;
        moveTimeoutTicks = 0;
        repathCooldown = 0;
        getNavigation().stop();
    }

    private void tryStartDivination(FakePlayer proxyPlayer, BeyonderHolder holder) {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        boolean started = false;
        ResourceLocation entityId = ResourceLocation.tryParse(DivinationConfig.DEBUG_DIVINATION_SKILL_ID);
        if (entityId != null && ForgeRegistries.ENTITY_TYPES.containsKey(entityId)) {
            started = startEntityDivination(proxyPlayer, holder, entityId);
        }

        if (!started) {
            ServerPlayer target = findTarget(serverLevel);
            if (target == null) {
                retryCooldown = 40;
                return;
            }
            started = Astrolabe.handleDivinationCommand(proxyPlayer, target.getGameProfile().getName());
            if (!started) {
                startFallbackDivination(proxyPlayer, holder, target);
            }
        }
        retryCooldown = 40;
    }

    private boolean startEntityDivination(FakePlayer proxyPlayer, BeyonderHolder holder, ResourceLocation entityId) {
        int range = computeRange(holder.getDivination(), DivinationTargetType.ENTITY);
        DivinationQuery query = new DivinationQuery(
                DivinationTargetType.ENTITY,
                entityId.toString(),
                range,
                Math.max(1024, range * 4),
                256,
                40
        );
        DivinationTaskManager.get().start(proxyPlayer, query, DivinationChannelMode.LIVE);
        return true;
    }

    private void startFallbackDivination(FakePlayer proxyPlayer, BeyonderHolder holder, ServerPlayer target) {
        int range = computeRange(holder.getDivination(), DivinationTargetType.PLAYER);
        DivinationQuery query = new DivinationQuery(
                DivinationTargetType.PLAYER,
                target.getUUID().toString(),
                range,
                Math.max(1024, range * 4),
                256,
                40
        );
        DivinationTaskManager.get().start(proxyPlayer, query, DivinationChannelMode.LIVE);
    }

    @Nullable
    private ServerPlayer findTarget(ServerLevel level) {
        List<ServerPlayer> candidates = level.players();
        return candidates.stream()
                .filter(player -> !player.isSpectator())
                .min(Comparator.comparingDouble(player -> player.distanceToSqr(this)))
                .orElse(null);
    }

    private int computeRange(double divinationLevel, DivinationTargetType type) {
        double coefficient = switch (type) {
            case BLOCK, ENTITY -> DivinationConfig.BLOCK_ENTITY_RANGE_COEFFICIENT;
            case PLAYER, POI, STRUCTURE, BIOME -> DivinationConfig.LARGE_TARGET_RANGE_COEFFICIENT;
        };
        if (divinationLevel >= DivinationConfig.MAX_DIVINATION_LEVEL) {
            return DivinationConfig.MAX_DIVINATION_DISTANCE;
        }
        double radius = coefficient * Math.pow(Math.max(1.0, divinationLevel), DivinationConfig.RANGE_EXPONENT);
        radius = Math.min(radius, DivinationConfig.MAX_DIVINATION_DISTANCE);
        return Math.max(1, (int) Math.ceil(radius));
    }

    @Override
    protected String debugEntityName() {
        return DivinationConfig.DEBUG_DIVINATION_ENTITY_NAME;
    }

    @Override
    protected String profileKey() {
        return "lotm_divination_tester";
    }
}
