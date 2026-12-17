package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.DripstoneSupport;
import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Extends stalactite attachment and growth to dripstone slabs and stairs.
 */
@Mixin(SpeleothemBlock.class)
abstract class DripstoneSupportMixin {
    @Redirect(method = "canGrow", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/LevelReader;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState vediaBlocks$dripstoneGrowthSupport(LevelReader level, BlockPos pos) {
        BlockState support = level.getBlockState(pos);
        return (Object) this == Blocks.POINTED_DRIPSTONE ? TerrainVegetation.originalMaterial(support) : support;
    }

    @Redirect(method = "isValidSpeleothemPlacement", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;isFaceSturdy(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z"))
    private boolean vediaBlocks$attachStalactite(BlockState support, BlockGetter level, BlockPos pos, Direction face) {
        return ((Object) this == Blocks.POINTED_DRIPSTONE && face == Direction.DOWN && DripstoneSupport.isShapedDripstone(support))
                || support.isFaceSturdy(level, pos, face);
    }

    @Inject(method = "getShape", at = @At("RETURN"), cancellable = true)
    private void vediaBlocks$alignStalactiteShape(BlockState state, BlockGetter level, BlockPos pos,
                                                 CollisionContext context, CallbackInfoReturnable<VoxelShape> info) {
        Vec3 offset = DripstoneSupport.offset(level, pos, state);
        if (offset != Vec3.ZERO) {
            info.setReturnValue(info.getReturnValue().move(offset));
        }
    }
}
