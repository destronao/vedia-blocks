package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Uses the original material of a compatible shape when applying vanilla plant survival rules.
 */
@Mixin(VegetationBlock.class)
abstract class VegetationSlabMixin {
    @ModifyArg(method = "canSurvive", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/block/VegetationBlock;mayPlaceOn(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z"), index = 0)
    private BlockState vediaBlocks$useSlabMaterial(BlockState soil) {
        return TerrainVegetation.baseSoil(soil);
    }
}
