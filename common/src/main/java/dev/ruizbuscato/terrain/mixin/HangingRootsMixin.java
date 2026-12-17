package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.HangingRootsBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Lets hanging roots attach beneath rooted dirt slabs and stairs.
 */
@Mixin(HangingRootsBlock.class)
abstract class HangingRootsMixin {
    @Redirect(method = "canSurvive", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;isFaceSturdy(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z"))
    private boolean vediaBlocks$attachToShapedRootedDirt(BlockState ceiling, BlockGetter level, BlockPos pos, Direction face) {
        return TerrainVegetation.isShapedRootedDirt(ceiling) || ceiling.isFaceSturdy(level, pos, face);
    }
}
