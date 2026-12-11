package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LiquidBlock.class)
abstract class LiquidBubbleColumnMixin {
    @ModifyVariable(method = "tryScheduleBubbleBlockColumn", at = @At("HEAD"), argsOnly = true)
    private BlockState vediaBlocks$scheduleAboveWaterloggedBase(BlockState below) {
        return TerrainVegetation.bubbleColumnBase(below);
    }
}
