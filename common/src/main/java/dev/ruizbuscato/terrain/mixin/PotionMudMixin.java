package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.BlockVariant;
import dev.ruizbuscato.TerrainShapes;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Preserves the geometry of a dirt slab or stair when a water bottle converts it to mud.
 */
@Mixin(PotionItem.class)
abstract class PotionMudMixin {
    @Redirect(method = "useOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;defaultBlockState()Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState vediaBlocks$mudWithOriginalShape(Block mud, UseOnContext context) {
        var soil = context.getLevel().getBlockState(context.getClickedPos());
        return TerrainShapes.replaceMaterial(soil, BlockVariant.MUD);
    }
}
