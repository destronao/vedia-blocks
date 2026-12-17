package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Adapts the support check and direction of bubble columns to the mod's waterlogged shapes.
 */
@Mixin(BubbleColumnBlock.class)
abstract class BubbleColumnBaseMixin {
    @ModifyVariable(method = "getColumnState", at = @At("HEAD"), argsOnly = true, name = {"belowState", "arg1"})
    private static BlockState vediaBlocks$resolveColumnDirection(BlockState belowState) {
        return TerrainVegetation.bubbleColumnBase(belowState);
    }

    @Redirect(method = "canSurvive", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/LevelReader;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState vediaBlocks$validateColumnBase(LevelReader level, BlockPos pos) {
        return TerrainVegetation.bubbleColumnBase(level.getBlockState(pos));
    }
}
