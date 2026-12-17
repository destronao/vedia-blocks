package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LeafLitterBlock;
import net.minecraft.world.level.block.SegmentableBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets segmented vegetation use dry slabs and stairs as support.
 */
@Mixin({LeafLitterBlock.class, VegetationBlock.class})
abstract class GroundCoverPlacementMixin {
    @Inject(method = "canSurvive", at = @At("HEAD"), cancellable = true)
    private void vediaBlocks$allowGroundCoverOnShapes(BlockState state, LevelReader level, BlockPos pos,
                                                     CallbackInfoReturnable<Boolean> info) {
        if (state.getBlock() instanceof SegmentableBlock
                && TerrainVegetation.canSupportGroundCover(level.getBlockState(pos.below()))) {
            info.setReturnValue(true);
        }
    }
}
