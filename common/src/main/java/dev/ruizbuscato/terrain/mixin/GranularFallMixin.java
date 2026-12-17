package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.FallingShapes;
import dev.ruizbuscato.GranularLayerBlock;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Preserves the layer count in drops after a failed landing and keeps double slabs from becoming waterlogged on landing.
 */
@Mixin(FallingBlockEntity.class)
abstract class GranularFallMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/entity/item/FallingBlockEntity;spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private ItemEntity vediaBlocks$dropFallingPieces(FallingBlockEntity entity, ServerLevel level, ItemLike item) {
        BlockState state = entity.getBlockState();
        if (state.getBlock() instanceof GranularLayerBlock) {
            return entity.spawnAtLocation(level, new ItemStack(item, state.getValue(GranularLayerBlock.LAYERS)));
        }
        if (FallingShapes.isDoubleSlab(state)) {
            return entity.spawnAtLocation(level, new ItemStack(item, 2));
        }
        return entity.spawnAtLocation(level, item);
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/block/state/BlockState;hasProperty(Lnet/minecraft/world/level/block/state/properties/Property;)Z"))
    private boolean vediaBlocks$keepDoubleSlabsDry(BlockState state, Property<?> property) {
        return !FallingShapes.isDoubleSlab(state) && state.hasProperty(property);
    }
}
