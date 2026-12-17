package dev.ruizbuscato;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SegmentableBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowyBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Maps the mod's shapes to the vanilla materials they represent.
 * <p>Calculates the offsets used by rendering, selection, and collision to align plants, snow, and fire
 * with partial surfaces.
 */
public final class TerrainVegetation {
    private static final Map<Block, BlockState> SOILS = new ConcurrentHashMap<>();
    private static final double STEP_CLEARANCE = 0.125;
    private static final Vec3 RECESSED_SURFACE = new Vec3(0, -1.0 / 16.0, 0);
    private static final Map<Direction, VoxelShape> GROUND_COVER_QUARTERS =
            Shapes.rotateHorizontal(Block.box(0, 0, 0, 8, 16, 8));

    private TerrainVegetation() {}

    /**
     * Maps a registered shape to the default state of its vanilla material.
     */
    static <T extends Block> T register(T shape, BlockVariant variant) {
        SOILS.put(shape, variant.source().defaultBlockState());
        return shape;
    }

    /**
     * Uses vanilla soul sand or magma as the bubble column base when the matching shape is waterlogged.
     */
    public static BlockState bubbleColumnBase(BlockState state) {
        if (state.hasProperty(SlabBlock.WATERLOGGED) && state.getValue(SlabBlock.WATERLOGGED)) {
            BlockState material = SOILS.get(state.getBlock());
            if (material != null && (material.is(Blocks.SOUL_SAND) || material.is(Blocks.MAGMA_BLOCK))) {
                return material;
            }
        }
        return state;
    }

    /**
     * Resolves the vanilla material of a dry shape. Returns the supplied state if it contains fluid.
     */
    public static BlockState baseSoil(BlockState state) {
        if (!state.getFluidState().isEmpty()) {
            return state;
        }
        return originalMaterial(state);
    }

    /**
     * Returns the vanilla state associated with a shape, including waterlogged shapes.
     */
    public static BlockState originalMaterial(BlockState state) {
        return SOILS.getOrDefault(state.getBlock(), state);
    }

    public static boolean canSupportGroundCover(BlockState soil) {
        return (soil.getBlock() instanceof SlabBlock || soil.getBlock() instanceof StairBlock)
                && soil.getFluidState().isEmpty();
    }

    /**
     * Removes the empty quadrant from the vanilla outline of three-segment ground cover.
     */
    public static VoxelShape groundCoverOutline(BlockGetter level, BlockPos pos, BlockState plant, VoxelShape outline) {
        if (!(plant.getBlock() instanceof SegmentableBlock segments) || !canSupportGroundCover(level.getBlockState(pos.below()))) {
            return outline;
        }
        Direction facing = plant.getValue(BlockStateProperties.HORIZONTAL_FACING);
        int amount = plant.getValue(segments.getSegmentAmountProperty());
        if (amount != 3) {
            return outline;
        }

        for (int i = 0; i < amount; i++) {
            facing = facing.getCounterClockWise();
        }
        return Shapes.joinUnoptimized(outline, GROUND_COVER_QUARTERS.get(facing), BooleanOp.ONLY_FIRST);
    }

    public static boolean supportsSnowLayer(BlockState state) {
        return state.hasProperty(SnowyBlock.SNOWY) && baseSoil(state) != state;
    }

    /**
     * Returns a mask of the quadrants where vegetation, snow, or fire should move down by half a block.
     */
    public static int lowPlantQuarters(BlockGetter level, BlockPos pos, BlockState plant) {
        if (plant.getBlock() instanceof CropBlock) {
            return TerrainShapes.lowCropQuarters(level, pos.below());
        }
        boolean snow = plant.is(Blocks.SNOW);
        boolean followsSurface = snow || plant.getBlock() instanceof SegmentableBlock || plant.getBlock() instanceof BaseFireBlock
                || plant.is(Blocks.MOSS_CARPET) || plant.is(Blocks.PALE_MOSS_CARPET);
        if (!followsSurface && !(plant.getBlock() instanceof VegetationBlock)) {
            return 0;
        }
        BlockState soil = level.getBlockState(plantBase(level, pos, plant).below());
        if (snow && !supportsSnowLayer(soil)) {
            return 0;
        }
        BlockState material = baseSoil(soil);
        if (followsSurface ? !canSupportGroundCover(soil) : material == soil) {
            return 0;
        }
        if (soil.getBlock() instanceof SlabBlock && soil.getValue(SlabBlock.TYPE) == SlabType.BOTTOM) {
            return TerrainShapes.ALL_CROP_QUARTERS;
        }
        if ((followsSurface || plant.getBlock() instanceof NetherWartBlock && material.is(Blocks.SOUL_SAND))
                && soil.getBlock() instanceof StairBlock && soil.getValue(StairBlock.HALF) == Half.BOTTOM) {
            return TerrainShapes.lowerStairQuarters(soil, level, pos.below());
        }
        return 0;
    }

    public static boolean isShapedRootedDirt(BlockState state) {
        return !state.is(Blocks.ROOTED_DIRT) && originalMaterial(state).is(Blocks.ROOTED_DIRT);
    }

    /**
     * Returns a mask of the quadrants where hanging roots should move up to meet their support.
     */
    public static int raisedRootQuarters(BlockGetter level, BlockPos pos, BlockState plant) {
        if (!plant.is(Blocks.HANGING_ROOTS)) {
            return 0;
        }
        BlockPos ceilingPos = pos.above();
        BlockState ceiling = level.getBlockState(ceilingPos);
        if (!isShapedRootedDirt(ceiling)) {
            return 0;
        }
        if (ceiling.getBlock() instanceof SlabBlock && ceiling.getValue(SlabBlock.TYPE) == SlabType.TOP) {
            return TerrainShapes.ALL_CROP_QUARTERS;
        }
        if (!(ceiling.getBlock() instanceof StairBlock) || ceiling.getValue(StairBlock.HALF) != Half.TOP) {
            return 0;
        }

        VoxelShape shape = ceiling.getShape(level, ceilingPos);
        int raised = 0;
        for (int z = 0; z < 2; z++) {
            for (int x = 0; x < 2; x++) {
                if (shape.min(Direction.Axis.Y, z * 0.5 + 0.25, x * 0.5 + 0.25) >= 0.5) {
                    raised |= 1 << (x + 2 * z);
                }
            }
        }
        return raised;
    }

    /**
     * Aligns the plant with its support's actual height. Uses the lower half of double plants as the origin
     * and retains the seeded quadrant so existing plants keep their position.
     */
    public static Vec3 plantOffset(BlockGetter level, BlockPos pos, BlockState plant) {
        if (plant.is(Blocks.POINTED_DRIPSTONE)) {
            return DripstoneSupport.offset(level, pos, plant);
        }
        if (plant.getBlock() instanceof SegmentableBlock || plant.getBlock() instanceof BaseFireBlock) {
            BlockState soil = level.getBlockState(pos.below());
            if (canSupportGroundCover(soil)) {
                BlockState material = baseSoil(soil);
                if (material.is(Blocks.DIRT_PATH) || material.is(Blocks.FARMLAND)) {
                    return RECESSED_SURFACE;
                }
            }
            return Vec3.ZERO;
        }
        if (!(plant.getBlock() instanceof VegetationBlock) || plant.getBlock() instanceof CropBlock
                || plant.getBlock() instanceof NetherWartBlock) {
            return Vec3.ZERO;
        }
        BlockPos base = plantBase(level, pos, plant);
        BlockPos soilPos = base.below();
        BlockState soil = level.getBlockState(soilPos);
        if (!(soil.getBlock() instanceof StairBlock) || baseSoil(soil) == soil) {
            return Vec3.ZERO;
        }

        Vec3 natural = plant.getOffset(pos);
        Vec3 rootOffset = plant.getOffset(base);
        double x = rootOffset.x;
        double z = rootOffset.z;
        if (soil.getValue(StairBlock.HALF) == Half.BOTTOM) {
            long seed = Mth.getSeed(base.getX(), base.getY(), base.getZ());
            x = clearStepEdge(x, (seed & 1L) == 0);
            z = clearStepEdge(z, (seed & 2L) == 0);
        }

        double height = soil.getShape(level, soilPos).max(Direction.Axis.Y, 0.5 + z, 0.5 + x);
        return new Vec3(x - natural.x, height - 1, z - natural.z);
    }

    private static double clearStepEdge(double offset, boolean positive) {
        if (Math.abs(offset) >= STEP_CLEARANCE) {
            return offset;
        }
        double side = offset == 0 ? (positive ? 1 : -1) : Math.signum(offset);
        return side * STEP_CLEARANCE;
    }

    /**
     * Uses the lower half's position as the origin for two-block-tall plants.
     */
    private static BlockPos plantBase(BlockGetter level, BlockPos pos, BlockState plant) {
        if (plant.getBlock() instanceof DoublePlantBlock && plant.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER) {
            BlockState lower = level.getBlockState(pos.below());
            if (lower.is(plant.getBlock()) && lower.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER) {
                return pos.below();
            }
        }
        return pos;
    }
}
