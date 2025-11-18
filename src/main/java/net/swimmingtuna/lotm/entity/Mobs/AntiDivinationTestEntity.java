package net.swimmingtuna.lotm.entity.Mobs;

import net.minecraftforge.common.util.FakePlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.caps.BeyonderHolder;
import net.swimmingtuna.lotm.caps.BeyonderHolderAttacher;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.item.divination.DivinationConfig;
import net.swimmingtuna.lotm.item.divination.task.AntiDivinationBubbleManager;

public class AntiDivinationTestEntity extends TestingPlayerMobEntity {

    public AntiDivinationTestEntity(EntityType<? extends PlayerMobEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void configureProxyStats(FakePlayer proxyPlayer) {
        BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(proxyPlayer);
        BeyonderClass pathway = BeyonderClassInit.APPRENTICE.get();
        holder.setPathwayAndSequence(pathway, 4);
        holder.setAntiDivination(DivinationConfig.DEBUG_ANTIDIVINATION_SKILL_BLOCK_DIVINATION);
        holder.setDivination(0);
        holder.setSpirituality(holder.getMaxSpirituality());
    }

    @Override
    protected void refreshProxyStats(FakePlayer proxyPlayer) {
        BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(proxyPlayer);
        BeyonderClass pathway = BeyonderClassInit.APPRENTICE.get();
        if (!holder.currentClassMatches(pathway) || holder.getSequence() != 4) {
            holder.setPathwayAndSequence(pathway, 4);
        }
        holder.setAntiDivination(DivinationConfig.DEBUG_ANTIDIVINATION_SKILL_BLOCK_DIVINATION);
        holder.setDivination(0);
        holder.setSpirituality(holder.getMaxSpirituality());
    }

    @Override
    protected void tickTesterServer(FakePlayer proxyPlayer) {
        BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(proxyPlayer);
        holder.setSpirituality(holder.getMaxSpirituality());
        AntiDivinationBubbleManager.get().markDirty(proxyPlayer.getUUID());
    }

    @Override
    protected String debugEntityName() {
        return DivinationConfig.DEBUG_ANTIDIVINATION_ENTITY_NAME;
    }

    @Override
    protected String profileKey() {
        return "lotm_antidivination_tester";
    }
}
