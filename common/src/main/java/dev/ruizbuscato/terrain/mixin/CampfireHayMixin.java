package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(CampfireBlock.class)
abstract class CampfireHayMixin {
    @ModifyVariable(method = "isSmokeSource", at = @At("HEAD"), argsOnly = true)
    private BlockState vediaBlocks$recognizeHayShapes(BlockState below) {
        return TerrainVegetation.originalMaterial(below);
    }
}
