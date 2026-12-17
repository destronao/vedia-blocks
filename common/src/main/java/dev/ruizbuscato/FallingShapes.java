package dev.ruizbuscato;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Implements gravity for sand and gravel stairs and slabs.
 * The falling entity carries the block state through the fall and landing.
 */
public final class FallingShapes {
    private static final int FALL_DELAY = 2;

    private FallingShapes() {}

    /**
     * Returns whether the shape is a double slab, which must stay dry when it lands.
     */
    public static boolean isDoubleSlab(BlockState state) {
        return state.getBlock() instanceof Slab && state.getValue(SlabBlock.TYPE) == SlabType.DOUBLE;
    }

    /**
     * Turns an unsupported shape into a falling block entity carrying its current state.
     */
    private static void fallIfUnsupported(BlockState state, ServerLevel level, BlockPos pos) {
        if (pos.getY() >= level.getMinY() && FallingBlock.isFree(level.getBlockState(pos.below()))) {
            FallingBlockEntity.fall(level, pos, state);
        }
    }

    static final class Slab extends SlabBlock {
        Slab(Properties properties) {
            super(properties);
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean movedByPiston) {
            super.onPlace(state, level, pos, previous, movedByPiston);
            level.scheduleTick(pos, this, FALL_DELAY);
        }

        @Override
        protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                         Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
            ticks.scheduleTick(pos, this, FALL_DELAY);
            return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            fallIfUnsupported(state, level, pos);
        }
    }

    static final class Stairs extends StairBlock implements Fallable {
        Stairs(BlockState source, Properties properties) {
            super(source, properties);
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean movedByPiston) {
            super.onPlace(state, level, pos, previous, movedByPiston);
            level.scheduleTick(pos, this, FALL_DELAY);
        }

        @Override
        protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                         Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
            ticks.scheduleTick(pos, this, FALL_DELAY);
            return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            fallIfUnsupported(state, level, pos);
        }

        @Override
        public void onLand(Level level, BlockPos pos, BlockState state, BlockState replaced, FallingBlockEntity entity) {
            BlockState landed = level.getBlockState(pos);
            if (landed.is(this) && landed.getValue(SHAPE) != state.getValue(SHAPE)) {
                level.setBlock(pos, landed.setValue(SHAPE, state.getValue(SHAPE)), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }
}
