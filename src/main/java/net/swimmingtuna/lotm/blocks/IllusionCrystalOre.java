package net.swimmingtuna.lotm.blocks;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.swimmingtuna.lotm.init.ItemInit;

import java.util.Collections;
import java.util.List;

public class IllusionCrystalOre extends Block {
    public IllusionCrystalOre(Properties pProperties) {
        super(pProperties);
    }

    // Override to drop a custom item instead of the block itself
    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        // Check if silk touch is being used
        ItemStack tool = builder.getOptionalParameter(LootContextParams.TOOL);
        if (tool != null && tool.isEnchanted()) {
            // Check for silk touch enchantment
            int silkTouchLevel = tool.getEnchantmentLevel(Enchantments.SILK_TOUCH);
            if (silkTouchLevel > 0) {
                // Return the block itself when using silk touch
                return Collections.singletonList(new ItemStack(this));
            }
        }

        // Return your custom item drop
        return Collections.singletonList(new ItemStack(ItemInit.ILLUSION_CRYSTAL.get(), 1));
    }
}
