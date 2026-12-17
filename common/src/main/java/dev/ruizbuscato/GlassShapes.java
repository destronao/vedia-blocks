package dev.ruizbuscato;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Defines how glass slabs and stairs handle shared faces, lighting, and transparency.
 */
final class GlassShapes {
    private GlassShapes() {}

    /**
     * Returns whether a piece of the same glass completely covers the shared face so it can be skipped during rendering.
     */
    private static boolean coversFace(Block material, BlockState state, BlockState neighbor, Direction direction) {
        Block block = neighbor.getBlock();
        Block otherMaterial = switch (block) {
            case Stairs stairs -> stairs.material();
            case Slab slab -> slab.material;
            default -> block;
        };
        if (otherMaterial != material) {
            return false;
        }

        VoxelShape face = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).getFaceShape(direction);
        VoxelShape adjacent = neighbor.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
                .getFaceShape(direction.getOpposite());
        return !Shapes.joinIsNotEmpty(face, adjacent, BooleanOp.ONLY_FIRST);
    }

    static final class Stairs extends StairBlock {
        Stairs(BlockState material, Properties properties) {
            super(material, properties);
        }

        private Block material() {
            return baseState.getBlock();
        }

        @Override
        protected boolean skipRendering(BlockState state, BlockState neighbor, Direction direction) {
            return coversFace(baseState.getBlock(), state, neighbor, direction);
        }

        @Override
        protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.empty();
        }

        @Override
        protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
            return 1.0F;
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state) {
            return !baseState.is(Blocks.TINTED_GLASS) && !state.getValue(WATERLOGGED);
        }

        @Override
        protected int getLightDampening(BlockState state) {
            return baseState.is(Blocks.TINTED_GLASS) ? 15 : super.getLightDampening(state);
        }
    }

    static final class Slab extends SlabBlock {
        private final Block material;

        Slab(Block material, Properties properties) {
            super(properties);
            this.material = material;
        }

        @Override
        protected boolean skipRendering(BlockState state, BlockState neighbor, Direction direction) {
            return coversFace(material, state, neighbor, direction);
        }

        @Override
        protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.empty();
        }

        @Override
        protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
            return 1.0F;
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state) {
            return material != Blocks.TINTED_GLASS && !state.getValue(WATERLOGGED);
        }

        @Override
        protected int getLightDampening(BlockState state) {
            return material == Blocks.TINTED_GLASS ? 15 : super.getLightDampening(state);
        }
    }
}
