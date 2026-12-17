package dev.ruizbuscato;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.SnowyBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


/**
 * Creates terrain stairs and slabs and applies the rules specific to their materials.
 * <p>Both loaders share the collision shapes, spreading behavior, and farmland moisture rules defined here.
 */
public final class TerrainShapes {
    private static final Map<VoxelShape, VoxelShape> RECESSED_SHAPES = new ConcurrentHashMap<>();
    private static final Map<VoxelShape, VoxelShape> MUD_COLLISION_SHAPES = new ConcurrentHashMap<>();
    private static final double PIXEL = 1.0 / 16.0;

    private TerrainShapes() {}

    public static final int ALL_CROP_QUARTERS = 0b1111;

    /**
     * Returns the bit mask of low quadrants on a crop support.
     */
    public static int lowCropQuarters(BlockGetter level, BlockPos soilPos) {
        BlockState soil = level.getBlockState(soilPos);
        if (soil.getBlock() instanceof FarmlandSlab && soil.getValue(SlabBlock.TYPE) == SlabType.BOTTOM) {
            return ALL_CROP_QUARTERS;
        }
        if (!(soil.getBlock() instanceof FarmlandStairs) || soil.getValue(StairBlock.HALF) != Half.BOTTOM) {
            return 0;
        }

        return lowerStairQuarters(soil, level, soilPos);
    }

    /**
     * Samples each stair quadrant to identify the lower tread.
     */
    static int lowerStairQuarters(BlockState soil, BlockGetter level, BlockPos soilPos) {
        VoxelShape soilShape = soil.getShape(level, soilPos);
        int lowQuarters = 0;
        for (int z = 0; z < 2; z++) {
            for (int x = 0; x < 2; x++) {
                if (soilShape.max(Direction.Axis.Y, z * 0.5 + 0.25, x * 0.5 + 0.25) <= 0.5) {
                    lowQuarters |= 1 << (x + 2 * z);
                }
            }
        }
        return lowQuarters;
    }

    /**
     * Clips the outline by quadrant and moves the selected pieces vertically.
     */
    public static VoxelShape shiftPlantOutline(VoxelShape outline, int quarters, double offset) {
        if (quarters == 0 || outline.isEmpty()) {
            return outline;
        }
        if (quarters == ALL_CROP_QUARTERS) {
            return outline.move(0, offset, 0);
        }

        VoxelShape result = Shapes.empty();
        AABB bounds = outline.bounds();
        for (int z = 0; z < 2; z++) {
            for (int x = 0; x < 2; x++) {
                VoxelShape quarter = Shapes.box(
                        x == 0 ? Math.min(bounds.minX, 0.5) : 0.5, bounds.minY,
                        z == 0 ? Math.min(bounds.minZ, 0.5) : 0.5,
                        x == 1 ? Math.max(bounds.maxX, 0.5) : 0.5, bounds.maxY,
                        z == 1 ? Math.max(bounds.maxZ, 0.5) : 0.5);
                VoxelShape part = Shapes.joinUnoptimized(outline, quarter, BooleanOp.AND);
                if ((quarters & (1 << (x + 2 * z))) != 0) {
                    part = part.move(0, offset, 0);
                }
                result = Shapes.or(result, part);
            }
        }
        return result;
    }

    /**
     * Lowers the top of each continuous eight-by-eight-pixel column.
     */
    private static VoxelShape recessTops(VoxelShape shape, double recess) {
        List<AABB> boxes = shape.toAabbs();
        VoxelShape result = Shapes.empty();
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 2; z++) {
                double centerX = x * 0.5 + 0.25;
                double centerZ = z * 0.5 + 0.25;
                double bottom = 1;
                double top = 0;
                for (AABB box : boxes) {
                    if (centerX > box.minX && centerX < box.maxX && centerZ > box.minZ && centerZ < box.maxZ) {
                        bottom = Math.min(bottom, box.minY);
                        top = Math.max(top, box.maxY);
                    }
                }
                if (top > bottom) {
                    result = Shapes.or(result, Shapes.box(x * 0.5, bottom, z * 0.5,
                            (x + 1) * 0.5, top - recess, (z + 1) * 0.5));
                }
            }
        }
        return result;
    }

    /**
     * Creates a stair with the falling, glass, or terrain behavior required by its material.
     */
    public static StairBlock stairs(BlockVariant variant, BlockBehaviour.Properties properties) {
        BlockState source = variant.source().defaultBlockState();
        StairBlock stairs;
        if (variant.isGlass()) {
            return new GlassShapes.Stairs(source, properties);
        }
        if (variant == BlockVariant.FARMLAND) {
            stairs = new FarmlandStairs(source, properties);
        } else if (variant == BlockVariant.GRASS_BLOCK) {
            stairs = new GrassStairs(source, properties, new Behavior(variant, false));
        } else if (variant.hasSnowySurface()) {
            stairs = new SnowyStairs(source, properties, new Behavior(variant, false));
        } else if (isFertilizable(variant)) {
            stairs = new FertilizableStairs(source, properties, new Behavior(variant, false));
        } else if (hasBehavior(variant)) {
            stairs = new TerrainStairs(source, properties, new Behavior(variant, false));
        } else if (GranularLayerBlock.MATERIALS.contains(variant.source())) {
            stairs = new FallingShapes.Stairs(source, properties);
        } else {
            stairs = new StairBlock(source, properties);
        }
        return TerrainVegetation.register(stairs, variant);
    }

    /**
     * Creates a slab with the falling, glass, or terrain behavior required by its material.
     */
    public static SlabBlock slab(BlockVariant variant, BlockBehaviour.Properties properties) {
        SlabBlock slab;
        if (variant.isGlass()) {
            return new GlassShapes.Slab(variant.source(), properties);
        }
        if (variant == BlockVariant.FARMLAND) {
            slab = new FarmlandSlab(properties);
        } else if (variant == BlockVariant.GRASS_BLOCK) {
            slab = new GrassSlab(properties, new Behavior(variant, true));
        } else if (variant.hasSnowySurface()) {
            slab = new SnowySlab(properties, new Behavior(variant, true));
        } else if (isFertilizable(variant)) {
            slab = new FertilizableSlab(properties, new Behavior(variant, true));
        } else if (hasBehavior(variant)) {
            slab = new TerrainSlab(properties, new Behavior(variant, true));
        } else if (GranularLayerBlock.MATERIALS.contains(variant.source())) {
            slab = new FallingShapes.Slab(properties);
        } else {
            slab = new SlabBlock(properties);
        }
        return TerrainVegetation.register(slab, variant);
    }

    /**
     * Replaces the material while preserving the shape and compatible state properties.
     */
    public static BlockState replaceMaterial(BlockState state, BlockVariant material) {
        Block block = state.getBlock();
        if (block instanceof SlabBlock || block instanceof StairBlock) {
            return shapedBlock(material, block instanceof SlabBlock).withPropertiesOf(state);
        }
        return material.source().defaultBlockState();
    }

    private static Block shapedBlock(BlockVariant material, boolean slab) {
        String id = slab ? material.slabId() : material.stairsId();
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(WoodVariant.NAMESPACE, id));
    }

    private static boolean isFertilizable(BlockVariant variant) {
        return variant == BlockVariant.NETHERRACK
                || variant == BlockVariant.ROOTED_DIRT || variant == BlockVariant.MOSS || variant == BlockVariant.PALE_MOSS
                || isNylium(variant);
    }

    private static boolean isNylium(BlockVariant variant) {
        return variant == BlockVariant.CRIMSON_NYLIUM || variant == BlockVariant.WARPED_NYLIUM;
    }

    private static boolean hasBehavior(BlockVariant variant) {
        return variant == BlockVariant.MAGMA || variant == BlockVariant.GRASS_BLOCK
                || variant == BlockVariant.DIRT || variant == BlockVariant.DIRT_PATH || variant == BlockVariant.HAY_BLOCK
                || variant == BlockVariant.MUD || variant.source() == Blocks.CRYING_OBSIDIAN;
    }

    private static BlockBehaviour.Properties properties(BlockBehaviour.Properties properties, Behavior behavior) {
        BlockVariant variant = behavior.variant;
        return variant == BlockVariant.GRASS_BLOCK || variant == BlockVariant.MYCELIUM || variant == BlockVariant.DIRT
                || variant == BlockVariant.FARMLAND || isNylium(variant) ? properties.randomTicks() : properties;
    }

    /**
     * Groups the material rules shared by a stair and its matching slab.
     */
    private record Behavior(BlockVariant variant, boolean slab) {
        private VoxelShape surfaceShape(VoxelShape shape) {
            return variant.hasRecessedTop() ? RECESSED_SHAPES.computeIfAbsent(shape, s -> recessTops(s, PIXEL)) : shape;
        }

        private VoxelShape collisionShape(VoxelShape shape) {
            return variant == BlockVariant.MUD ? MUD_COLLISION_SHAPES.computeIfAbsent(shape, s -> recessTops(s, 2 * PIXEL)) : shape;
        }

        private Block block(BlockVariant material) {
            return block(material, slab);
        }

        private Block block(BlockVariant material, boolean slabShape) {
            return shapedBlock(material, slabShape);
        }

        private void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (variant.source() == Blocks.CRYING_OBSIDIAN) {
                CryingObsidianParticles.animateTick(state, level, pos, random);
            }
        }

        private void stepOn(Level level, BlockPos pos, Entity entity) {
            if (variant == BlockVariant.MAGMA) {
                Blocks.MAGMA_BLOCK.stepOn(level, pos, Blocks.MAGMA_BLOCK.defaultBlockState(), entity);
            }
        }

        private void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (variant == BlockVariant.GRASS_BLOCK || variant == BlockVariant.MYCELIUM) {
                spreadSurface(state, level, pos, random);
            } else if (variant == BlockVariant.DIRT) {
                growSurface(state, level, pos, random);
            } else if (isNylium(variant) && !canKeepGrass(state, level, pos)) {
                level.setBlockAndUpdate(pos, block(BlockVariant.NETHERRACK).withPropertiesOf(state));
            } else if (variant == BlockVariant.FARMLAND) {
                irrigate(state, level, pos);
            }
        }

        /**
         * Checks the block above for solidity when deciding whether a path or farmland reverts to dirt.
         */
        private boolean losesSurface(LevelReader level, BlockPos pos) {
            BlockState above = level.getBlockState(pos.above());
            if (variant == BlockVariant.DIRT_PATH) {
                return above.isSolid() && !(above.getBlock() instanceof FenceGateBlock);
            }
            return variant == BlockVariant.FARMLAND && above.isSolid() && !above.is(BlockTags.MAINTAINS_FARMLAND);
        }

        private void checkCover(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                Direction direction) {
            if (direction == Direction.UP && losesSurface(level, pos)) {
                ticks.scheduleTick(pos, state.getBlock(), 1);
            }
        }

        private void tick(BlockState state, ServerLevel level, BlockPos pos) {
            if (losesSurface(level, pos)) {
                changeToDirt(state, level, pos);
            }
        }

        /**
         * Spreads grass or mycelium between full blocks and compatible shapes while preserving the target shape.
         */
        private void spreadSurface(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!canKeepGrass(state, level, pos)) {
                changeToDirt(state, level, pos);
                return;
            }
            if (level.getMaxLocalRawBrightness(pos.above()) < 9) {
                return;
            }

            for (int attempt = 0; attempt < 4; attempt++) {
                BlockPos target = pos.offset(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1);
                if (!level.hasChunkAt(target)) {
                    continue;
                }
                BlockState soil = level.getBlockState(target);
                Block surface = spreadTarget(soil);
                if (surface != null && canGrowGrass(soil, level, target)) {
                    level.setBlockAndUpdate(target, withSnowAbove(surface.withPropertiesOf(soil), level, target));
                }
            }
        }

        /**
         * Applies the material's bone meal behavior to the shape.
         */
        private void growSurface(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!canGrowGrass(state, level, pos)) {
                return;
            }
            for (int attempt = 0; attempt < 4; attempt++) {
                BlockPos source = pos.offset(random.nextInt(3) - 1, random.nextInt(5) - 1, random.nextInt(3) - 1);
                if (!level.hasChunkAt(source)) {
                    continue;
                }
                BlockState surface = level.getBlockState(source);
                BlockVariant material = surface.is(Blocks.GRASS_BLOCK) ? BlockVariant.GRASS_BLOCK
                        : surface.is(Blocks.MYCELIUM) ? BlockVariant.MYCELIUM : null;
                if (material != null && level.getMaxLocalRawBrightness(source.above()) >= 9
                        && canKeepGrass(surface, level, source)) {
                    level.setBlockAndUpdate(pos, withSnowAbove(block(material).withPropertiesOf(state), level, pos));
                    return;
                }
            }
        }

        private Block spreadTarget(BlockState state) {
            if (state.is(Blocks.DIRT)) {
                return variant.source();
            }
            if (state.is(block(BlockVariant.DIRT))) {
                return block(variant);
            }
            if (state.is(otherShape(BlockVariant.DIRT))) {
                return otherShape(variant);
            }
            return null;
        }

        private Block otherShape(BlockVariant material) {
            return block(material, !slab);
        }

        /**
         * Updates farmland moisture based on nearby water and rain.
         */
        private void irrigate(BlockState state, ServerLevel level, BlockPos pos) {
            int moisture = state.getValue(FarmlandBlock.MOISTURE);
            boolean supportedCrop = level.getBlockState(pos.above()).is(BlockTags.MAINTAINS_FARMLAND);
            if (losesSurface(level, pos)) {
                changeToDirt(state, level, pos);
            } else if (level.isRainingAt(pos.above()) || nearWater(level, pos)) {
                if (moisture < FarmlandBlock.MAX_MOISTURE) {
                    level.setBlock(pos, state.setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS);
                }
            } else if (moisture > 0) {
                level.setBlock(pos, state.setValue(FarmlandBlock.MOISTURE, moisture - 1), Block.UPDATE_CLIENTS);
            } else if (!supportedCrop) {
                changeToDirt(state, level, pos);
            }
        }

        /**
         * Cushions a fall on hay or attempts to trample farmland, depending on the material.
         */
        private boolean handleFallOn(Level level, BlockState state, BlockPos pos, Entity entity, double distance) {
            if (variant == BlockVariant.HAY_BLOCK) {
                Blocks.HAY_BLOCK.fallOn(level, Blocks.HAY_BLOCK.defaultBlockState(), pos, entity, distance);
                return true;
            }
            trample(level, state, pos, entity, distance);
            return false;
        }

        private void trample(Level level, BlockState state, BlockPos pos, Entity entity, double distance) {
            if (variant != BlockVariant.FARMLAND || !(level instanceof ServerLevel server)
                    || !(entity instanceof LivingEntity) || level.getRandom().nextFloat() >= distance - 0.5
                    || entity.getBbWidth() * entity.getBbWidth() * entity.getBbHeight() <= 0.512F) {
                return;
            }
            boolean allowed = entity instanceof Player player
                    ? !server.getServer().isUnderSpawnProtection(server, pos, player)
                    : server.getGameRules().get(GameRules.MOB_GRIEFING);
            if (allowed) {
                changeToDirt(state, server, pos);
            }
        }

        private void changeToDirt(BlockState state, ServerLevel level, BlockPos pos) {
            level.setBlockAndUpdate(pos, block(BlockVariant.DIRT).withPropertiesOf(state));
        }
    }

    private static BlockState withSnowAbove(BlockState state, LevelReader level, BlockPos pos) {
        return state.hasProperty(SnowyBlock.SNOWY) ? state.setValue(SnowyBlock.SNOWY, level.getBlockState(pos.above()).is(BlockTags.SNOW)) : state;
    }

    /**
     * Checks the cover above the surface without including the slab's own top face.
     */
    private static boolean canKeepGrass(BlockState state, LevelReader level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        if (state.getFluidState().is(FluidTags.WATER) || above.getFluidState().isFull()) {
            return false;
        }
        if (above.is(Blocks.SNOW) && above.getValue(SnowLayerBlock.LAYERS) == 1) {
            return true;
        }
        return LightEngine.getLightDampeningInto(Blocks.AIR.defaultBlockState(), above, Direction.UP,
                above.getLightDampening()) < 15;
    }

    private static boolean canGrowGrass(BlockState state, LevelReader level, BlockPos pos) {
        return canKeepGrass(state, level, pos) && !level.getFluidState(pos.above()).is(FluidTags.WATER);
    }

    private static boolean nearWater(ServerLevel level, BlockPos pos) {
        for (BlockPos candidate : BlockPos.betweenClosed(pos.offset(-4, 0, -4), pos.offset(4, 1, 4))) {
            if (level.hasChunkAt(candidate) && level.getFluidState(candidate).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Connects shared terrain rules to stair behavior.
     */
    private static class TerrainStairs extends StairBlock {
        private final Behavior behavior;

        TerrainStairs(BlockState source, Properties properties, Behavior behavior) {
            super(source, TerrainShapes.properties(properties, behavior));
            this.behavior = behavior;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return behavior.surfaceShape(super.getShape(state, level, pos, context));
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return behavior.collisionShape(super.getCollisionShape(state, level, pos, context));
        }

        @Override
        protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
            return behavior.variant == BlockVariant.MUD ? getShape(state, level, pos, CollisionContext.empty())
                    : super.getBlockSupportShape(state, level, pos);
        }

        @Override
        protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return behavior.variant == BlockVariant.MUD ? getShape(state, level, pos, context)
                    : super.getVisualShape(state, level, pos, context);
        }

        @Override
        @NullMarked
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            BlockState state = super.getStateForPlacement(context);
            return withSnowAbove(state, context.getLevel(), context.getClickedPos());
        }

        public Behavior behavior() {
            return behavior;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            super.animateTick(state, level, pos, random);
            behavior.animateTick(state, level, pos, random);
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            behavior.stepOn(level, pos, entity);
            super.stepOn(level, pos, state, entity);
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            behavior.randomTick(state, level, pos, random);
        }

        @Override
        protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                         Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
            behavior.checkCover(state, level, ticks, pos, direction);
            BlockState updated = super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
            return direction == Direction.UP && updated.hasProperty(SnowyBlock.SNOWY)
                    ? updated.setValue(SnowyBlock.SNOWY, neighbor.is(BlockTags.SNOW)) : updated;
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            behavior.tick(state, level, pos);
        }

        @Override
        public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double distance) {
            if (!behavior.handleFallOn(level, state, pos, entity, distance)) {
                super.fallOn(level, state, pos, entity, distance);
            }
        }
    }

    /**
     * Connects shared terrain rules to slab behavior.
     */
    private static class TerrainSlab extends SlabBlock {
        private final Behavior behavior;

        TerrainSlab(Properties properties, Behavior behavior) {
            super(TerrainShapes.properties(properties, behavior));
            this.behavior = behavior;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return behavior.surfaceShape(super.getShape(state, level, pos, context));
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return behavior.collisionShape(super.getCollisionShape(state, level, pos, context));
        }

        @Override
        protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
            return behavior.variant == BlockVariant.MUD ? getShape(state, level, pos, CollisionContext.empty())
                    : super.getBlockSupportShape(state, level, pos);
        }

        @Override
        protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return behavior.variant == BlockVariant.MUD ? getShape(state, level, pos, context)
                    : super.getVisualShape(state, level, pos, context);
        }

        @Override
        public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
            BlockState state = super.getStateForPlacement(context);
            return state == null ? null : withSnowAbove(state, context.getLevel(), context.getClickedPos());
        }

        public Behavior behavior() {
            return behavior;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            super.animateTick(state, level, pos, random);
            behavior.animateTick(state, level, pos, random);
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            behavior.stepOn(level, pos, entity);
            super.stepOn(level, pos, state, entity);
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            behavior.randomTick(state, level, pos, random);
        }

        @Override
        protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                         Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
            behavior.checkCover(state, level, ticks, pos, direction);
            BlockState updated = super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
            return direction == Direction.UP && updated.hasProperty(SnowyBlock.SNOWY)
                    ? updated.setValue(SnowyBlock.SNOWY, neighbor.is(BlockTags.SNOW)) : updated;
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            behavior.tick(state, level, pos);
        }

        @Override
        public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double distance) {
            if (!behavior.handleFallOn(level, state, pos, entity, distance)) {
                super.fallOn(level, state, pos, entity, distance);
            }
        }
    }

    /**
     * Adds a snowy block state to a terrain slab.
     */
    private static class SnowySlab extends TerrainSlab {
        SnowySlab(Properties properties, Behavior behavior) {
            super(properties, behavior);
            registerDefaultState(defaultBlockState().setValue(SnowyBlock.SNOWY, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(SnowyBlock.SNOWY);
        }
    }

    /**
     * Adds a snowy block state to a terrain stair.
     */
    private static class SnowyStairs extends TerrainStairs {
        SnowyStairs(BlockState source, Properties properties, Behavior behavior) {
            super(source, properties, behavior);
            registerDefaultState(defaultBlockState().setValue(SnowyBlock.SNOWY, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(SnowyBlock.SNOWY);
        }
    }

    private static final class GrassSlab extends SnowySlab implements FertilizableTerrain {
        GrassSlab(Properties properties, Behavior behavior) {
            super(properties, behavior);
        }
    }

    private static final class GrassStairs extends SnowyStairs implements FertilizableTerrain {
        GrassStairs(BlockState source, Properties properties, Behavior behavior) {
            super(source, properties, behavior);
        }
    }

    private static final class FertilizableSlab extends TerrainSlab implements FertilizableTerrain {
        FertilizableSlab(Properties properties, Behavior behavior) {
            super(properties, behavior);
        }
    }

    private static final class FertilizableStairs extends TerrainStairs implements FertilizableTerrain {
        FertilizableStairs(BlockState source, Properties properties, Behavior behavior) {
            super(source, properties, behavior);
        }
    }

    /**
     * Shares bone meal checks and effects between stairs and slabs.
     */
    private interface FertilizableTerrain extends BonemealableBlock {
        Behavior behavior();

        @Override
        default boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
            if (!state.getFluidState().isEmpty()) {
                return false;
            }
            if (behavior().variant == BlockVariant.NETHERRACK) {
                return level.getBlockState(pos.above()).propagatesSkylightDown() && nearbyNylium(level, pos) != 0;
            }
            Block original = behavior().variant.source();
            return ((BonemealableBlock) original).isValidBonemealTarget(level, pos, original.defaultBlockState(), source);
        }

        @Override
        default boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state,
                                        BonemealSource source) {
            return true;
        }

        @Override
        default void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state,
                                    BonemealSource source) {
            if (behavior().variant == BlockVariant.NETHERRACK) {
                int nearby = nearbyNylium(level, pos);
                if (nearby != 0) {
                    BlockVariant next = nearby == 2 || (nearby == 3 && random.nextBoolean())
                            ? BlockVariant.WARPED_NYLIUM : BlockVariant.CRIMSON_NYLIUM;
                    level.setBlockAndUpdate(pos, behavior().block(next).withPropertiesOf(state));
                }
                return;
            }
            Block original = behavior().variant.source();
            ((BonemealableBlock) original).performBonemeal(level, random, pos, original.defaultBlockState(), source);
        }

        @Override
        default Type getType() {
            return behavior().variant == BlockVariant.ROOTED_DIRT ? Type.GROWER : Type.NEIGHBOR_SPREADER;
        }

        @Override
        default BlockPos getParticlePos(BlockPos pos) {
            return behavior().variant == BlockVariant.ROOTED_DIRT ? pos.below() : pos;
        }

        private int nearbyNylium(LevelReader level, BlockPos pos) {
            int found = 0;
            for (BlockPos candidate : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                if (!level.hasChunkAt(candidate)) {
                    continue;
                }
                BlockState soil = TerrainVegetation.baseSoil(level.getBlockState(candidate));
                if (soil.is(Blocks.CRIMSON_NYLIUM)) {
                    found |= 1;
                } else if (soil.is(Blocks.WARPED_NYLIUM)) {
                    found |= 2;
                }
                if (found == 3) {
                    break;
                }
            }
            return found;
        }
    }

    /**
     * Represents a farmland stair with moisture and fertility properties for crop growth.
     */
    private static final class FarmlandStairs extends TerrainStairs {
        FarmlandStairs(BlockState source, Properties properties) {
            super(source, properties, new Behavior(BlockVariant.FARMLAND, false));
            registerDefaultState(defaultBlockState().setValue(FarmlandBlock.MOISTURE, 0));
        }

        /**
         * Exposes hydration to NeoForge's crop growth calculation.
         */
        public boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) {
            return state.getValue(FarmlandBlock.MOISTURE) > 0;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(FarmlandBlock.MOISTURE);
        }
    }

    /**
     * Represents a farmland slab with moisture and fertility properties for crop growth.
     */
    private static final class FarmlandSlab extends TerrainSlab {
        FarmlandSlab(Properties properties) {
            super(properties, new Behavior(BlockVariant.FARMLAND, true));
            registerDefaultState(defaultBlockState().setValue(FarmlandBlock.MOISTURE, 0));
        }

        /**
         * Exposes hydration to NeoForge's crop growth calculation.
         */
        public boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) {
            return state.getValue(FarmlandBlock.MOISTURE) > 0;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(FarmlandBlock.MOISTURE);
        }
    }
}
