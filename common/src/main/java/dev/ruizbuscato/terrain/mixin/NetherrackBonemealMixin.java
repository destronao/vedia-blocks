package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.world.level.block.NetherrackBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Recognizes nearby nylium shapes when checking and applying bone meal conversion of netherrack.
 */
@Mixin(NetherrackBlock.class)
abstract class NetherrackBonemealMixin {
    @ModifyVariable(method = {"lambda$isValidBonemealTarget$0", "lambda$performBonemeal$0", "lambda$performBonemeal$1"},
            at = @At("HEAD"), argsOnly = true, name = {"blockState", "arg0", "arg3"}, require = 3)
    private static BlockState vediaBlocks$recognizeShapedNylium(BlockState blockState) {
        return TerrainVegetation.baseSoil(blockState);
    }
}
