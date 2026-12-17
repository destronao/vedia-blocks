package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Recognizes neighboring grass shapes when determining where bone meal can spread vegetation.
 */
@Mixin(GrassBlock.class)
abstract class GrassBonemealMixin {
    @Redirect(method = "stopBonemealSpread", at = @At(value = "INVOKE", ordinal = 0, target =
            "Lnet/minecraft/server/level/ServerLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState vediaBlocks$spreadAcrossGrassSlabs(ServerLevel level, BlockPos pos) {
        return TerrainVegetation.baseSoil(level.getBlockState(pos));
    }
}
