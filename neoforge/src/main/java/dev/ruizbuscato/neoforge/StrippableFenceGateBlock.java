package dev.ruizbuscato.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockTransformers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.phys.BlockHitResult;

final class StrippableFenceGateBlock extends FenceGateBlock {
    StrippableFenceGateBlock(Properties properties) {
        super(WoodType.OAK, properties);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        var transformer = stack.get(DataComponents.BLOCK_TRANSFORMER);
        if (transformer != null && transformer.is(BlockTransformers.AXE)) {
            // Let the axe apply the native transform before the gate can open or close.
            return InteractionResult.PASS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
}
