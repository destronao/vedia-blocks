package dev.ruizbuscato;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE;
import static net.minecraft.tags.BlockTags.MINEABLE_WITH_HOE;
import static net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE;
import static net.minecraft.tags.BlockTags.MINEABLE_WITH_SHOVEL;

/**
 * Defines a material in the stair and slab catalog outside the wood catalog.
 * <p>Each entry uses a vanilla block as the reference for textures and behavior.
 *
 * @param source reference vanilla block
 * @param sideTexture texture for the vertical faces
 * @param topTexture texture for the top face
 * @param bottomTexture texture for the bottom face
 * @param miningTool effective mining tool tag, or {@code null} if none is added
 * @param surfaceLayer whether the model needs to keep the surface layer on top
 */
public record BlockVariant(
        Block source,
        String sideTexture,
        String topTexture,
        String bottomTexture,
        @Nullable TagKey<Block> miningTool,
        boolean surfaceLayer
) {
    private static final TagKey<Block> AXE = MINEABLE_WITH_AXE;
    private static final TagKey<Block> HOE = MINEABLE_WITH_HOE;
    private static final TagKey<Block> PICKAXE = MINEABLE_WITH_PICKAXE;
    private static final TagKey<Block> SHOVEL = MINEABLE_WITH_SHOVEL;

    public static final BlockVariant OBSIDIAN = uniform(Blocks.OBSIDIAN, PICKAXE);
    public static final BlockVariant GRASS_BLOCK = surface(Blocks.GRASS_BLOCK,
            "grass_block_side", "grass_block_top", "dirt", SHOVEL);

    public static final BlockVariant MAGMA = uniform(Blocks.MAGMA_BLOCK, "magma", PICKAXE);
    public static final BlockVariant SOUL_SAND = uniform(Blocks.SOUL_SAND, SHOVEL);
    public static final BlockVariant SOUL_SOIL = uniform(Blocks.SOUL_SOIL, SHOVEL);
    public static final BlockVariant CLAY = uniform(Blocks.CLAY, SHOVEL);
    public static final BlockVariant MUD = uniform(Blocks.MUD, SHOVEL);
    public static final BlockVariant DIRT = uniform(Blocks.DIRT, SHOVEL);
    public static final BlockVariant COARSE_DIRT = uniform(Blocks.COARSE_DIRT, SHOVEL);
    public static final BlockVariant ROOTED_DIRT = uniform(Blocks.ROOTED_DIRT, SHOVEL);
    public static final BlockVariant MOSS = uniform(Blocks.MOSS_BLOCK, HOE);
    public static final BlockVariant PALE_MOSS = uniform(Blocks.PALE_MOSS_BLOCK, HOE);
    public static final BlockVariant MYCELIUM = surface(Blocks.MYCELIUM, "mycelium_side", "mycelium_top", "dirt", SHOVEL);
    public static final BlockVariant PODZOL = surface(Blocks.PODZOL, "podzol_side", "podzol_top", "dirt", SHOVEL);
    public static final BlockVariant DIRT_PATH = surface(Blocks.DIRT_PATH, "dirt_path_side", "dirt_path_top", "dirt", SHOVEL);
    public static final BlockVariant FARMLAND = new BlockVariant(Blocks.FARMLAND,
            texture("dirt"), texture("farmland"), texture("dirt"), SHOVEL, false);

    public static final BlockVariant HAY_BLOCK = column(Blocks.HAY_BLOCK, "hay_block_side", "hay_block_top", HOE);
    public static final BlockVariant NETHERRACK = uniform(Blocks.NETHERRACK, PICKAXE);
    public static final BlockVariant CRIMSON_NYLIUM = surface(Blocks.CRIMSON_NYLIUM,
            "crimson_nylium_side", "crimson_nylium", "netherrack", PICKAXE);
    public static final BlockVariant WARPED_NYLIUM = surface(Blocks.WARPED_NYLIUM,
            "warped_nylium_side", "warped_nylium", "netherrack", PICKAXE);

    public static final List<BlockVariant> ALL = withGlassAndTerracotta(List.of(
            uniform(Blocks.DRIPSTONE_BLOCK, PICKAXE),
            uniform(Blocks.RED_SAND, SHOVEL),
            MAGMA,
            OBSIDIAN,
            uniform(Blocks.CRYING_OBSIDIAN, PICKAXE),
            CRIMSON_NYLIUM,
            SOUL_SAND,
            WARPED_NYLIUM,
            SOUL_SOIL,
            MYCELIUM,
            DIRT_PATH,
            DIRT,
            COARSE_DIRT,
            ROOTED_DIRT,
            MUD,
            CLAY,
            uniform(Blocks.GRAVEL, SHOVEL),
            uniform(Blocks.SAND, SHOVEL),
            NETHERRACK,
            column(Blocks.BASALT, "basalt_side", "basalt_top", PICKAXE),
            uniform(Blocks.SMOOTH_BASALT, PICKAXE),
            uniform(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, PICKAXE),
            uniform(Blocks.END_STONE, PICKAXE),
            uniform(Blocks.COAL_BLOCK, PICKAXE),
            uniform(Blocks.QUARTZ_BRICKS, PICKAXE),
            GRASS_BLOCK,
            PODZOL,
            uniform(Blocks.SMOOTH_STONE, PICKAXE),
            uniform(Blocks.CRACKED_STONE_BRICKS, PICKAXE),
            column(Blocks.DEEPSLATE, "deepslate", "deepslate_top", PICKAXE),
            uniform(Blocks.CRACKED_DEEPSLATE_BRICKS, PICKAXE),
            uniform(Blocks.CRACKED_DEEPSLATE_TILES, PICKAXE),
            uniform(Blocks.PACKED_MUD, PICKAXE),
            column(Blocks.CUT_SANDSTONE, "cut_sandstone", "sandstone_top", PICKAXE),
            column(Blocks.CUT_RED_SANDSTONE, "cut_red_sandstone", "red_sandstone_top", PICKAXE),
            uniform(Blocks.NETHER_WART_BLOCK, HOE),
            uniform(Blocks.RAW_IRON_BLOCK, PICKAXE),
            uniform(Blocks.RAW_COPPER_BLOCK, PICKAXE),
            uniform(Blocks.RAW_GOLD_BLOCK, PICKAXE),
            column(Blocks.MANGROVE_ROOTS, "mangrove_roots_side", "mangrove_roots_top", AXE),
            column(Blocks.MUDDY_MANGROVE_ROOTS, "muddy_mangrove_roots_side", "muddy_mangrove_roots_top", SHOVEL),
            uniform(Blocks.SNOW_BLOCK, "snow", SHOVEL),
            PALE_MOSS,
            MOSS,
            uniform(Blocks.WARPED_WART_BLOCK, HOE),
            uniform(Blocks.RED_MUSHROOM_BLOCK, AXE),
            uniform(Blocks.BROWN_MUSHROOM_BLOCK, AXE),
            uniform(Blocks.MUSHROOM_STEM, AXE),
            HAY_BLOCK,
            FARMLAND
    ));

    private static final Map<Block, TagKey<Block>> MINING_LEVELS = Map.of(
            Blocks.OBSIDIAN, BlockTags.NEEDS_DIAMOND_TOOL,
            Blocks.CRYING_OBSIDIAN, BlockTags.NEEDS_DIAMOND_TOOL,
            Blocks.RAW_IRON_BLOCK, BlockTags.NEEDS_STONE_TOOL,
            Blocks.RAW_COPPER_BLOCK, BlockTags.NEEDS_STONE_TOOL,
            Blocks.RAW_GOLD_BLOCK, BlockTags.NEEDS_IRON_TOOL
    );

    /**
     * Extends the catalog with the stained glass and dyed terracotta collections.
     */
    private static List<BlockVariant> withGlassAndTerracotta(List<BlockVariant> materials) {
        List<BlockVariant> variants = new ArrayList<>(materials);
        variants.add(uniform(Blocks.GLASS, null));
        variants.add(uniform(Blocks.TINTED_GLASS, null));
        Blocks.STAINED_GLASS.forEach(glass -> variants.add(uniform(glass, null)));
        variants.add(uniform(Blocks.TERRACOTTA, PICKAXE));
        Blocks.DYED_TERRACOTTA.forEach(terracotta -> variants.add(uniform(terracotta, PICKAXE)));
        return List.copyOf(variants);
    }

    private static BlockVariant uniform(Block source, @Nullable TagKey<Block> tool) {
        return uniform(source, sourceId(source), tool);
    }

    private static BlockVariant uniform(Block source, String name, @Nullable TagKey<Block> tool) {
        String texture = texture(name);
        return new BlockVariant(source, texture, texture, texture, tool, false);
    }

    private static BlockVariant column(Block source, String side, String end, TagKey<Block> tool) {
        return new BlockVariant(source, texture(side), texture(end), texture(end), tool, false);
    }

    private static BlockVariant surface(Block source, String side, String top, String bottom, TagKey<Block> tool) {
        return new BlockVariant(source, texture(side), texture(top), texture(bottom), tool, true);
    }

    private static String texture(String name) {
        return "minecraft:block/" + name;
    }

    private static String sourceId(Block source) {
        return BuiltInRegistries.BLOCK.getKey(source).getPath();
    }

    public String stairsId() {
        return sourceId(source) + "_stairs";
    }

    public String slabId() {
        return sourceId(source) + "_slab";
    }

    public boolean isGlass() {
        return source == Blocks.GLASS || source == Blocks.TINTED_GLASS || source instanceof StainedGlassBlock;
    }

    /**
     * Returns whether this shape needs a block property and model for a snowy surface.
     */
    public boolean hasSnowySurface() {
        return this == GRASS_BLOCK || this == MYCELIUM || this == PODZOL;
    }

    /**
     * Returns whether the surface should sit one pixel below its usual height.
     */
    public boolean hasRecessedTop() {
        return this == DIRT_PATH || this == FARMLAND;
    }

    /**
     * Returns whether the catalog also registers a slab for this material.
     */
    public boolean hasSlab() {
        return source != Blocks.SMOOTH_STONE && source != Blocks.CUT_SANDSTONE
                && source != Blocks.CUT_RED_SANDSTONE;
    }

    /**
     * Returns the required tool tier tag, or {@code null} if none is required.
     */
    public @Nullable TagKey<Block> miningLevel() {
        return MINING_LEVELS.get(source);
    }

    /**
     * Creates shape properties from the original state, with separate geometry and loot.
     */
    public BlockBehaviour.Properties newProperties() {
        var state = source.defaultBlockState();
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
                .strength(state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), source.getExplosionResistance())
                .mapColor(state.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO))
                .sound(state.getSoundType())
                .instrument(state.instrument())
                .lightLevel(ignored -> state.getLightEmission())
                .pushReaction(state.getPistonPushReaction());
        if (source == Blocks.SOUL_SAND) {
            properties.speedFactor(source.getSpeedFactor());
        }
        if (source == Blocks.SOUL_SAND || source == Blocks.MAGMA_BLOCK) {
            properties.postProcess((shape, level, pos) ->
                    TerrainVegetation.bubbleColumnBase(shape) != shape ? pos.above() : null);
        }
        if (state.requiresCorrectToolForDrops()) {
            properties.requiresCorrectToolForDrops();
        }
        if (isGlass()) {
            return properties
                    .noOcclusion()
                    .isValidSpawn((block, level, pos, entity) -> false)
                    .isRedstoneConductor((block, level, pos) -> false)
                    .isSuffocating((block, level, pos) -> false)
                    .isViewBlocking((block, level, pos, bounds) -> false);
        }
        if (source == Blocks.MANGROVE_ROOTS) {
            properties.noOcclusion();
        }
        return properties;
    }
}
