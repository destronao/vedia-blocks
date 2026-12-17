package dev.ruizbuscato;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public record WoodVariant(
        String sourceId,
        Block source,
        String sideTexture,
        String endTexture,
        String cutEndTexture,
        String cutSideTexture
) {
    public static final String NAMESPACE = "vedia-blocks";

    public static final List<WoodVariant> ALL = createCatalog();
    private static final Map<String, WoodVariant> BY_SOURCE_ID = ALL.stream()
            .collect(Collectors.toUnmodifiableMap(WoodVariant::sourceId, Function.identity()));

    private static List<WoodVariant> createCatalog() {
        List<WoodVariant> woods = new ArrayList<>();

        addFamily(woods, Blocks.SPRUCE_LOG, Blocks.SPRUCE_WOOD,
                Blocks.STRIPPED_SPRUCE_LOG, Blocks.STRIPPED_SPRUCE_WOOD);
        addFamily(woods, Blocks.OAK_LOG, Blocks.OAK_WOOD,
                Blocks.STRIPPED_OAK_LOG, Blocks.STRIPPED_OAK_WOOD);
        addFamily(woods, Blocks.BIRCH_LOG, Blocks.BIRCH_WOOD,
                Blocks.STRIPPED_BIRCH_LOG, Blocks.STRIPPED_BIRCH_WOOD);
        addFamily(woods, Blocks.JUNGLE_LOG, Blocks.JUNGLE_WOOD,
                Blocks.STRIPPED_JUNGLE_LOG, Blocks.STRIPPED_JUNGLE_WOOD);
        addFamily(woods, Blocks.ACACIA_LOG, Blocks.ACACIA_WOOD,
                Blocks.STRIPPED_ACACIA_LOG, Blocks.STRIPPED_ACACIA_WOOD);
        addFamily(woods, Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_WOOD,
                Blocks.STRIPPED_DARK_OAK_LOG, Blocks.STRIPPED_DARK_OAK_WOOD);
        addFamily(woods, Blocks.MANGROVE_LOG, Blocks.MANGROVE_WOOD,
                Blocks.STRIPPED_MANGROVE_LOG, Blocks.STRIPPED_MANGROVE_WOOD);
        addFamily(woods, Blocks.CHERRY_LOG, Blocks.CHERRY_WOOD,
                Blocks.STRIPPED_CHERRY_LOG, Blocks.STRIPPED_CHERRY_WOOD);
        addFamily(woods, Blocks.PALE_OAK_LOG, Blocks.PALE_OAK_WOOD,
                Blocks.STRIPPED_PALE_OAK_LOG, Blocks.STRIPPED_PALE_OAK_WOOD);
        addFamily(woods, Blocks.POPLAR_LOG, Blocks.POPLAR_WOOD,
                Blocks.STRIPPED_POPLAR_LOG, Blocks.STRIPPED_POPLAR_WOOD);

        addFamily(woods, Blocks.CRIMSON_STEM, Blocks.CRIMSON_HYPHAE,
                Blocks.STRIPPED_CRIMSON_STEM, Blocks.STRIPPED_CRIMSON_HYPHAE);
        addFamily(woods, Blocks.WARPED_STEM, Blocks.WARPED_HYPHAE,
                Blocks.STRIPPED_WARPED_STEM, Blocks.STRIPPED_WARPED_HYPHAE);

        woods.add(trunk(Blocks.BAMBOO_BLOCK, false));
        woods.add(trunk(Blocks.STRIPPED_BAMBOO_BLOCK, false));

        return List.copyOf(woods);
    }

    private static void addFamily(List<WoodVariant> woods,
                                  Block log, Block wood,
                                  Block strippedLog, Block strippedWood) {
        woods.add(trunk(log, true));
        woods.add(trunk(strippedLog, true));
        woods.add(fullWood(wood, id(log)));
        woods.add(fullWood(strippedWood, id(strippedLog)));
    }

    private static WoodVariant trunk(Block source, boolean useCutTexture) {
        String id = id(source);
        String side = "minecraft:block/" + id;
        String rings = side + "_top";
        String cut = useCutTexture
                ? NAMESPACE + ":block/" + id + "_cut"
                : side;

        return new WoodVariant(id, source, side, rings, rings, cut);
    }

    private static WoodVariant fullWood(Block source, String logId) {
        String side = "minecraft:block/" + logId;
        return new WoodVariant(id(source), source, side, side, side, side);
    }

    private static String id(Block source) {
        return BuiltInRegistries.BLOCK.getKey(source).getPath();
    }

    public BlockBehaviour.Properties newProperties() {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().strength(2.0F, 3.0F).sound(SoundType.WOOD);
        return source.defaultBlockState().ignitedByLava() ? properties.ignitedByLava() : properties;
    }

    public BlockBehaviour.Properties newShapeProperties() {
        return newProperties().instrument(source.defaultBlockState().instrument());
    }

    public WoodVariant strippedVariant() {
        return BY_SOURCE_ID.get("stripped_" + sourceId);
    }

    public String stairsId() {
        return sourceId + "_stairs";
    }

    public String slabId() {
        return sourceId + "_slab";
    }

    public boolean hasFence() {
        return !sourceId.endsWith("_log") && !sourceId.endsWith("_stem");
    }

    public String wallId() {
        return sourceId + "_wall";
    }

    public String fenceId() {
        return sourceId + "_fence";
    }

    public String fenceGateId() {
        return sourceId + "_fence_gate";
    }
}