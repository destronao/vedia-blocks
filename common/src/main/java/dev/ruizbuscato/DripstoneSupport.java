package dev.ruizbuscato;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

/**
 * Calculates where stalactites attach underneath dripstone slabs and stairs.
 * Every segment uses the same anchor at the top of the column so the joints stay aligned.
 */
public final class DripstoneSupport {
    private static final double ANCHOR_OFFSET = 2.0 / 16.0;
    /**
     * Offset for a stalactite attached to the underside of an upper slab.
     */
    private static final Vec3 HIGH_SLAB_OFFSET = new Vec3(0, 0.5, 0);

    private DripstoneSupport() {}

    public static boolean isShapedDripstone(BlockState state) {
        return !state.is(Blocks.DRIPSTONE_BLOCK) && TerrainVegetation.originalMaterial(state).is(Blocks.DRIPSTONE_BLOCK);
    }

    /**
     * Calculates the offset for the entire stalactite from its top attachment.
     */
    public static Vec3 offset(BlockGetter level, BlockPos pos, BlockState state) {
        if (!isStalactite(state)) {
            return Vec3.ZERO;
        }

        var ceilingPos = pos.mutable().move(Direction.UP);
        BlockState ceiling = level.getBlockState(ceilingPos);
        while (ceilingPos.getY() < level.getMaxY() && isStalactite(ceiling)) {
            ceilingPos.move(Direction.UP);
            ceiling = level.getBlockState(ceilingPos);
        }
        if (!isShapedDripstone(ceiling)) {
            return Vec3.ZERO;
        }
        if (ceiling.getBlock() instanceof SlabBlock && ceiling.getValue(SlabBlock.TYPE) == SlabType.TOP) {
            return HIGH_SLAB_OFFSET;
        }
        if (ceiling.getBlock() instanceof StairBlock && ceiling.getValue(StairBlock.HALF) == Half.TOP) {
            return stairAttachment(level, ceilingPos, ceiling, state.getOffset(pos));
        }
        return Vec3.ZERO;
    }

    private static boolean isStalactite(BlockState state) {
        return state.is(Blocks.POINTED_DRIPSTONE) && state.getValue(SpeleothemBlock.TIP_DIRECTION) == Direction.DOWN;
    }

    /**
     * Chooses a support quadrant that keeps the twelve-pixel-wide base within the block.
     */
    private static Vec3 stairAttachment(BlockGetter level, BlockPos pos, BlockState ceiling, Vec3 natural) {
        var shape = ceiling.getShape(level, pos);
        Vec3 closest = Vec3.ZERO;
        double closestDistance = Double.POSITIVE_INFINITY;
        for (int z = 0; z < 2; z++) {
            for (int x = 0; x < 2; x++) {
                if (shape.min(Direction.Axis.Y, z * 0.5 + 0.25, x * 0.5 + 0.25) > 0) {
                    continue;
                }
                double dx = (x == 0 ? -ANCHOR_OFFSET : ANCHOR_OFFSET) - natural.x;
                double dz = (z == 0 ? -ANCHOR_OFFSET : ANCHOR_OFFSET) - natural.z;
                double distance = dx * dx + dz * dz;
                if (distance < closestDistance) {
                    closest = new Vec3(dx, 0, dz);
                    closestDistance = distance;
                }
            }
        }
        return closest;
    }
}
