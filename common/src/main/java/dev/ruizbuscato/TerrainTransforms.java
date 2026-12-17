package dev.ruizbuscato;

import net.minecraft.core.Direction;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.core.component.BlockTransformer.BlockTransformData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.component.BlockTransformers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.stateproviders.CopyPropertiesProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.RuleBasedStateProvider;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Builds the shovel and hoe rules for terrain shapes.
 * <p>Fabric registers them at runtime and NeoForge's data generator serializes them as data.
 */
public final class TerrainTransforms {
    private TerrainTransforms() {}

    /**
     * Creates flattening and tilling rules for stairs and slabs. Preserves compatible properties
     * when replacing the material and retains the root drops when tilling rooted dirt.
     *
     * @param stairs lookup for registered stairs by material
     * @param slabs lookup for registered slabs by material
     * @return rules grouped by tool action
     */
    public static Map<ResourceKey<BlockTransformer>, List<BlockTransformData>> create(
            Function<BlockVariant, Block> stairs, Function<BlockVariant, Block> slabs) {
        var flatten = RuleBasedStateProvider.builder();
        var till = RuleBasedStateProvider.builder();
        var rootedDirt = RuleBasedStateProvider.builder();

        for (var shape : List.of(stairs, slabs)) {
            flatten.ifTrueThenProvide(withAirAbove(
                    shape.apply(BlockVariant.GRASS_BLOCK), shape.apply(BlockVariant.DIRT),
                    shape.apply(BlockVariant.PODZOL), shape.apply(BlockVariant.COARSE_DIRT),
                    shape.apply(BlockVariant.MYCELIUM), shape.apply(BlockVariant.ROOTED_DIRT)),
                    new CopyPropertiesProvider(shape.apply(BlockVariant.DIRT_PATH)));
            till.ifTrueThenProvide(withAirAbove(
                    shape.apply(BlockVariant.GRASS_BLOCK), shape.apply(BlockVariant.DIRT),
                    shape.apply(BlockVariant.DIRT_PATH)),
                    new CopyPropertiesProvider(shape.apply(BlockVariant.FARMLAND)));
            till.ifTrueThenProvide(withAirAbove(shape.apply(BlockVariant.COARSE_DIRT)),
                    new CopyPropertiesProvider(shape.apply(BlockVariant.DIRT)));
            rootedDirt.ifTrueThenProvide(BlockPredicate.matchesBlocks(shape.apply(BlockVariant.ROOTED_DIRT)),
                    new CopyPropertiesProvider(shape.apply(BlockVariant.DIRT)));
        }

        return Map.of(
                BlockTransformers.SHOVEL, List.of(BlockTransformData.builder(flatten.build())
                        .sound(SoundEvents.SHOVEL_FLATTEN).disallowedFaces(List.of(Direction.DOWN)).build()),
                BlockTransformers.HOE, List.of(
                        BlockTransformData.builder(till.build()).sound(SoundEvents.HOE_TILL)
                                .disallowedFaces(List.of(Direction.DOWN)).build(),
                        BlockTransformData.builder(rootedDirt.build()).sound(SoundEvents.HOE_TILL)
                                .loot(BuiltInLootTables.TILL_ROOTED_DIRT)
                                .dropStrategy(BlockTransformer.DropStrategy.CLICKED_FACE).build())
        );
    }

    private static BlockPredicate withAirAbove(Block... blocks) {
        return BlockPredicate.allOf(BlockPredicate.matchesBlocks(blocks),
                BlockPredicate.matchesTag(Direction.UP, BlockTags.AIR));
    }
}
