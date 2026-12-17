package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Lets hay shapes act as the base for a campfire smoke signal.
 */
@Mixin(CampfireBlock.class)
abstract class CampfireHayMixin {
    @ModifyVariable(method = "isSmokeSource", at = @At("HEAD"), argsOnly = true, name = {"blockState", "arg0", "arg1"})
    private BlockState vediaBlocks$recognizeHayShapes(BlockState blockState) {
        return TerrainVegetation.originalMaterial(blockState);
    }
}
