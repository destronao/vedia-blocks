package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(MushroomBlock.class)
abstract class MushroomSlabMixin {
    @ModifyVariable(method = "mayPlaceOn", at = @At("HEAD"), argsOnly = true)
    private BlockState vediaBlocks$useSlabMaterial(BlockState soil) {
        return TerrainVegetation.baseSoil(soil);
    }

    @Redirect(method = "canSurvive", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean vediaBlocks$checkSlabMushroomLightRule(BlockState soil, TagKey<Block> tag) {
        return TerrainVegetation.baseSoil(soil).is(tag);
    }
}
