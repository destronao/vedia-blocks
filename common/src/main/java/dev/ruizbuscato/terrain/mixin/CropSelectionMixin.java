package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets the player target an offset plant when the ray passes through the block supporting it.
 */
@Mixin(BlockGetter.class)
interface CropSelectionMixin {
    @Inject(method = "lambda$clip$0", at = @At("RETURN"), cancellable = true)
    private void vediaBlocks$pickShiftedPlant(ClipContext context, BlockPos pos,
                                             CallbackInfoReturnable<BlockHitResult> info) {
        if (((ClipContextAccessor) context).vediaBlocks$getBlockMode() != ClipContext.Block.OUTLINE) {
            return;
        }

        BlockGetter level = (BlockGetter) this;
        BlockHitResult original = info.getReturnValue();
        BlockHitResult nearest = original;
        BlockPos above = pos.above();
        BlockState crop = level.getBlockState(above);
        if (TerrainVegetation.lowPlantQuarters(level, above, crop) != 0
                || TerrainVegetation.plantOffset(level, above, crop).y < 0) {
            nearest = vediaBlocks$pickedNeighbor(context, level, pos, above, crop, nearest);
        }
        BlockPos below = pos.below();
        BlockState hanging = level.getBlockState(below);
        if (TerrainVegetation.raisedRootQuarters(level, below, hanging) != 0
                || TerrainVegetation.plantOffset(level, below, hanging).y > 0) {
            nearest = vediaBlocks$pickedNeighbor(context, level, pos, below, hanging, nearest);
        }
        if (nearest != original) {
            info.setReturnValue(nearest);
        }
    }

    @Unique
    private static BlockHitResult vediaBlocks$pickedNeighbor(ClipContext context, BlockGetter level, BlockPos cell,
                                                            BlockPos plantPos, BlockState plant, BlockHitResult previous) {
        BlockHitResult hit = context.getBlockShape(plant, level, plantPos).clip(context.getFrom(), context.getTo(), plantPos);
        if (hit != null && hit.getLocation().y >= cell.getY() && hit.getLocation().y < cell.getY() + 1
                && (previous == null || hit.getLocation().distanceToSqr(context.getFrom())
                < previous.getLocation().distanceToSqr(context.getFrom()))) {
            return hit;
        }
        return previous;
    }
}
