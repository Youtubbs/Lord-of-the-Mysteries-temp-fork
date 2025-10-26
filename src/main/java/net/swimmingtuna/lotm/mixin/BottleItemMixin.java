package net.swimmingtuna.lotm.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BottleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.swimmingtuna.lotm.init.BlockInit;
import net.swimmingtuna.lotm.init.ItemInit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BottleItem.class)
public abstract class BottleItemMixin {

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void injectUse(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        ItemStack stack = player.getItemInHand(hand);

        BlockHitResult hitResult = ItemInvoker.invokeGetPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hitResult.getType() != HitResult.Type.BLOCK) return;

        BlockPos pos = hitResult.getBlockPos();
        BlockState state = level.getBlockState(pos);

        // Only run if clicking on a water source block
        if (!state.getFluidState().isSource()) return;

        // === Check for special block nearby (3-block radius) ===
        boolean foundSpecialBlock = false;
        Block targetBlock = BlockInit.WELL_SAND.get();

        BlockPos.MutableBlockPos checkPos = new BlockPos.MutableBlockPos();
        for (int x = -3; x <= 3 && !foundSpecialBlock; x++) {
            for (int y = -3; y <= 3 && !foundSpecialBlock; y++) {
                for (int z = -3; z <= 3 && !foundSpecialBlock; z++) {
                    checkPos.set(pos.getX() + x, pos.getY() + y, pos.getZ() + z);
                    if (level.getBlockState(checkPos).is(targetBlock)) {
                        foundSpecialBlock = true;
                    }
                }
            }
        }

        if (foundSpecialBlock) {
            // === Give special item instead ===
            level.playSound(player, pos, SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1.0F, 1.0F);
            level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);

            ItemStack specialBottle = new ItemStack(ItemInit.ANCIENT_WELL_WATER.get());
            ItemStack result = ItemUtils.createFilledResult(stack, player, specialBottle);

            if (!level.isClientSide) {
                player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
            }

            cir.setReturnValue(InteractionResultHolder.sidedSuccess(result, level.isClientSide));
        }
    }
}
