package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Schedules a water update above waterlogged shapes that can produce bubble columns.
 */
@Mixin(LiquidBlock.class)
abstract class LiquidBubbleColumnMixin {
    @ModifyVariable(method = "tryScheduleBubbleBlockColumn", at = @At("HEAD"), argsOnly = true, name = {"stateBelow", "arg2", "arg3"})
    private BlockState vediaBlocks$scheduleAboveWaterloggedBase(BlockState stateBelow) {
        return TerrainVegetation.bubbleColumnBase(stateBelow);
    }
}
