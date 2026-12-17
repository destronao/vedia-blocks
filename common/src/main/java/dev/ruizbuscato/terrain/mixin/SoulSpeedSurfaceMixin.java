package dev.ruizbuscato.terrain.mixin;

import net.minecraft.advancements.predicates.entity.MovementAffectedByPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Identifies the shape an entity is standing on when applying Soul Speed.
 */
@Mixin(MovementAffectedByPredicate.class)
abstract class SoulSpeedSurfaceMixin {
    @Redirect(method = "matches", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getBlockPosBelowThatAffectsMyMovement()Lnet/minecraft/core/BlockPos;"))
    private BlockPos vediaBlocks$soulSpeedSurface(Entity entity) {
        BlockPos movementBase = entity.getBlockPosBelowThatAffectsMyMovement();
        if (entity.onGround()) {
            BlockPos support = entity.getOnPos();
            if (!support.equals(movementBase)) {
                var state = entity.level().getBlockState(support);
                if (state.is(BlockTags.SOUL_SPEED_BLOCKS)
                        && (state.getBlock() instanceof SlabBlock || state.getBlock() instanceof StairBlock)) {
                    return support;
                }
            }
        }
        return movementBase;
    }
}
