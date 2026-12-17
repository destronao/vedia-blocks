package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.TerrainShapes;
import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets snow survive on compatible shapes and aligns its collision with the supporting surface.
 */
@Mixin(SnowLayerBlock.class)
abstract class SnowLayerMixin {
    @Inject(method = "canSurvive", at = @At("HEAD"), cancellable = true)
    private void vediaBlocks$supportShapedSnow(BlockState state, LevelReader level, BlockPos pos,
                                                CallbackInfoReturnable<Boolean> info) {
        BlockState below = level.getBlockState(pos.below());
        if (TerrainVegetation.supportsSnowLayer(below) && !below.is(BlockTags.CANNOT_SUPPORT_SNOW_LAYER)) {
            info.setReturnValue(true);
        }
    }

    @Inject(method = "getCollisionShape", at = @At("RETURN"), cancellable = true)
    private void vediaBlocks$alignSnowCollision(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context,
                                                CallbackInfoReturnable<VoxelShape> info) {
        int quarters = TerrainVegetation.lowPlantQuarters(level, pos, state);
        if (quarters != 0) {
            info.setReturnValue(TerrainShapes.shiftPlantOutline(info.getReturnValue(), quarters, -0.5));
        }
    }
}
