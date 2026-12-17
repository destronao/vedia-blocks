package dev.ruizbuscato.mixin;

import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Lets Fabric's basalt formation check recognize shaped soul soil beneath lava.
 */
@Mixin(LiquidBlock.class)
abstract class LavaBasaltMixin {
    @Redirect(method = "shouldSpreadLiquid", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Ljava/lang/Object;)Z"))
    private boolean vediaBlocks$isBasaltBase(BlockState base, Object soulSoil) {
        return TerrainVegetation.baseSoil(base).is(Blocks.SOUL_SOIL);
    }
}
