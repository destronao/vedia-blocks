package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.blockpredicates.MatchingBlocksPredicate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Extends the material check so nylium shapes can participate in Nether vegetation placement.
 */
@Mixin(MatchingBlocksPredicate.class)
abstract class NyliumBonemealMixin {
    @Redirect(method = "test(Lnet/minecraft/world/level/block/state/BlockState;)Z", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/core/HolderSet;)Z"))
    private boolean vediaBlocks$matchNyliumSlabs(BlockState state, HolderSet<Block> blocks) {
        if (state.is(blocks)) {
            return true;
        }
        BlockState soil = TerrainVegetation.baseSoil(state);
        return (soil.is(Blocks.CRIMSON_NYLIUM) || soil.is(Blocks.WARPED_NYLIUM)) && soil.is(blocks);
    }
}
