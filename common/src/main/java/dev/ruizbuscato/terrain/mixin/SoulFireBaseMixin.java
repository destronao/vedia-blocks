package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.world.level.block.SoulFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Recognizes soul sand and soul soil slabs and stairs as support for soul fire.
 */
@Mixin(SoulFireBlock.class)
abstract class SoulFireBaseMixin {
    @ModifyVariable(method = "canSurviveOnBlock", at = @At("HEAD"), argsOnly = true, name = {"state", "arg0"})
    private static BlockState vediaBlocks$recognizeSoulSandAndSoilShapes(BlockState state) {
        return TerrainVegetation.baseSoil(state);
    }
}
