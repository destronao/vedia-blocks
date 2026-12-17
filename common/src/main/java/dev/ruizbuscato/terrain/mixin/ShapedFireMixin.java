package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Adjusts fire support on partial blocks and checks their original material for infinite burning.
 */
@Mixin(FireBlock.class)
abstract class ShapedFireMixin {
    @Redirect(method = {
            "getStateForPlacement(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;",
            "canSurvive", "tick"
    }, at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/block/state/BlockState;isFaceSturdy(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z"), require = 3)
    private boolean vediaBlocks$checkTopSupport(BlockState soil, BlockGetter level, BlockPos pos, Direction face) {
        if (face == Direction.UP && (soil.getBlock() instanceof SlabBlock || soil.getBlock() instanceof StairBlock)) {
            return TerrainVegetation.canSupportGroundCover(soil);
        }
        return soil.isFaceSturdy(level, pos, face);
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", ordinal = 0, target =
            "Lnet/minecraft/server/level/ServerLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState vediaBlocks$checkInfiniburnMaterial(ServerLevel level, BlockPos pos) {
        return TerrainVegetation.baseSoil(level.getBlockState(pos));
    }
}
