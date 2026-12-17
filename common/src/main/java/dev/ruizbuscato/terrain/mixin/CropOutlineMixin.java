package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.TerrainShapes;
import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adjusts selection outlines to the height of plants and roots on partial shapes.
 * Also allows collision checks for snow layers that extend outside their logical block cell.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class CropOutlineMixin {
    @Inject(method = "getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
            at = @At("RETURN"), cancellable = true)
    private void vediaBlocks$alignCropOutline(BlockGetter level, BlockPos pos, CollisionContext context,
                                             CallbackInfoReturnable<VoxelShape> info) {
        BlockState plant = (BlockState) (Object) this;
        VoxelShape original = info.getReturnValue();
        VoxelShape outline = TerrainVegetation.groundCoverOutline(level, pos, plant, original);
        int lowQuarters = TerrainVegetation.lowPlantQuarters(level, pos, plant);
        if (lowQuarters != 0) {
            outline = TerrainShapes.shiftPlantOutline(outline, lowQuarters, -0.5);
        }
        int raisedRoots = TerrainVegetation.raisedRootQuarters(level, pos, plant);
        if (raisedRoots != 0) {
            outline = TerrainShapes.shiftPlantOutline(outline, raisedRoots, 0.5);
        }
        // SpeleothemBlock shifts both the collision shape and the outline.
        Vec3 offset = plant.is(Blocks.POINTED_DRIPSTONE) ? Vec3.ZERO : TerrainVegetation.plantOffset(level, pos, plant);
        if (offset != Vec3.ZERO) {
            outline = outline.move(offset);
        }
        if (outline != original) {
            info.setReturnValue(outline);
        }
    }

    @Inject(method = "hasLargeCollisionShape", at = @At("RETURN"), cancellable = true)
    private void vediaBlocks$checkSnowInCellBelow(CallbackInfoReturnable<Boolean> info) {
        BlockState state = (BlockState) (Object) this;
        if (!info.getReturnValue() && state.is(Blocks.SNOW) && state.getValue(SnowLayerBlock.LAYERS) > 1) {
            info.setReturnValue(true);
        }
    }

    @Inject(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
            at = @At("HEAD"), cancellable = true)
    private void vediaBlocks$usePositionDependentSnowCollision(BlockGetter level, BlockPos pos, CallbackInfoReturnable<VoxelShape> info) {
        BlockState state = (BlockState) (Object) this;
        if (state.is(Blocks.SNOW) && TerrainVegetation.lowPlantQuarters(level, pos, state) != 0) {
            info.setReturnValue(state.getCollisionShape(level, pos, CollisionContext.empty()));
        }
    }
}
