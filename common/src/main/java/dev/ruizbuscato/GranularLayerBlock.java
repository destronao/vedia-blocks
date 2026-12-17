package dev.ruizbuscato;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * Represents one to eight stackable layers of sand, red sand, or gravel.
 * The layer count determines the height, and the block inherits the original material's gravity.
 */
public final class GranularLayerBlock extends FallingBlock {
    public static final List<Block> MATERIALS = List.of(Blocks.SAND, Blocks.RED_SAND, Blocks.GRAVEL);
    public static final int MAX_LAYERS = 8;
    public static final IntegerProperty LAYERS = BlockStateProperties.LAYERS;
    private static final VoxelShape[] SHAPES = Block.boxes(MAX_LAYERS, layers -> Block.column(16, 0, layers * 2));
    private final FallingBlock material;

    public GranularLayerBlock(Block material, Properties properties) {
        super(properties);
        this.material = (FallingBlock) material;
        registerDefaultState(stateDefinition.any().setValue(LAYERS, 1));
    }

    public static String id(Block material) {
        return BuiltInRegistries.BLOCK.getKey(material).getPath() + "_layer";
    }

    /**
     * Copies the material properties while giving the new block its own loot table.
     */
    public static Properties properties(Block material) {
        return BlockBehaviour.Properties.ofLegacyCopy(material);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LAYERS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(LAYERS)];
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos belowPos = pos.below();
        BlockState below = level.getBlockState(belowPos);
        return isFree(below) || Block.isFaceFull(below.getCollisionShape(level, belowPos), Direction.UP);
    }

    /**
     * Applies vanilla gravity or breaks the layer when a partial surface stops the entity without supporting it.
     */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.canSurvive(level, pos)) {
            super.tick(state, level, pos, random);
        } else {
            level.destroyBlock(pos, true);
        }
    }

    /**
     * Lets the player add another layer of the same material from above until the maximum is reached.
     */
    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return context.getItemInHand().is(asItem()) && state.getValue(LAYERS) < MAX_LAYERS
                && (!context.replacingClickedOnBlock() || context.getClickedFace() == Direction.UP);
    }

    /**
     * Places the first layer or increases the layer count within the same cell.
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState existing = context.getLevel().getBlockState(context.getClickedPos());
        return existing.is(this)
                ? existing.setValue(LAYERS, Math.min(MAX_LAYERS, existing.getValue(LAYERS) + 1))
                : defaultBlockState();
    }

    @Override
    public int getDustColor(BlockState state, BlockGetter level, BlockPos pos) {
        return material.getDustColor(material.defaultBlockState(), level, pos);
    }
}
