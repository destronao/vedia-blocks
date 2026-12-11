package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.world.level.block.SoulFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(SoulFireBlock.class)
abstract class SoulFireBaseMixin {
    @ModifyVariable(method = "canSurviveOnBlock", at = @At("HEAD"), argsOnly = true)
    private static BlockState vediaBlocks$recognizeSoulSandAndSoilShapes(BlockState below) {
        return TerrainVegetation.baseSoil(below);
    }
}
