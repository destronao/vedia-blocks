package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.BlockVariant;
import dev.ruizbuscato.TerrainShapes;
import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Lets dripstone dry mud slabs and stairs into clay while preserving their shape.
 * The search starts at the topmost stalactite and finds the mud above its support block.
 */
@Mixin(PointedDripstoneBlock.class)
abstract class DripstoneMudMixin {
    @Redirect(method = {"lambda$getFluidAboveStalactite$0", "maybeTransferFluid"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Ljava/lang/Object;)Z"), require = 2)
    private static boolean vediaBlocks$isMud(BlockState state, Object mud) {
        return TerrainVegetation.originalMaterial(state).is((Block) mud);
    }

    @Redirect(method = "maybeTransferFluid", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;defaultBlockState()Lnet/minecraft/world/level/block/state/BlockState;"))
    private static BlockState vediaBlocks$driedClay(Block clay, BlockState state, ServerLevel level,
                                                    BlockPos pos, float randomValue) {
        return TerrainShapes.replaceMaterial(level.getBlockState(pos.above(2)), BlockVariant.CLAY);
    }
}
