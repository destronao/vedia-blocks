package dev.ruizbuscato.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import dev.ruizbuscato.TerrainTransforms;
import dev.ruizbuscato.VediaBlocks;
import dev.ruizbuscato.WoodVariant;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.BlockTransformer.BlockTransformData;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.component.BlockTransformers;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.stateproviders.CopyPropertiesProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.RuleBasedStateProvider;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

/**
 * Serializes wood stripping and terrain transforms into a NeoForge data map.
 * Stripping preserves compatible properties from the original block.
 */
final class NeoForgeTransformData implements DataProvider {
    private final Path path;
    private final CompletableFuture<HolderLookup.Provider> registries;

    NeoForgeTransformData(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        this.path = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("neoforge/data_maps/block_transformer/block_transform_appenders.json");
        this.registries = registries;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        RuleBasedStateProvider.Builder rules = RuleBasedStateProvider.builder();
        for (WoodVariant wood : WoodVariant.ALL) {
            WoodVariant stripped = wood.strippedVariant();
            if (stripped != null) {
                rules.ifTrueThenProvide(BlockPredicate.matchesBlocks(VediaBlocks.stairsFor(wood)),
                        new CopyPropertiesProvider(VediaBlocks.stairsFor(stripped)));
                rules.ifTrueThenProvide(BlockPredicate.matchesBlocks(VediaBlocks.slabFor(wood)),
                        new CopyPropertiesProvider(VediaBlocks.slabFor(stripped)));
                if (wood.hasFence()) {
                    rules.ifTrueThenProvide(BlockPredicate.matchesBlocks(VediaBlocks.fenceFor(wood)),
                            new CopyPropertiesProvider(VediaBlocks.fenceFor(stripped)));
                    rules.ifTrueThenProvide(BlockPredicate.matchesBlocks(VediaBlocks.fenceGateFor(wood)),
                            new CopyPropertiesProvider(VediaBlocks.fenceGateFor(stripped)));
                    rules.ifTrueThenProvide(BlockPredicate.matchesBlocks(VediaBlocks.wallFor(wood)),
                            new CopyPropertiesProvider(VediaBlocks.wallFor(stripped)));
                }
            }
        }

        BlockTransformData stripping = BlockTransformData.builder(rules.build())
                .sound(SoundEvents.AXE_STRIP)
                .itemDamagePerUse(1)
                .build();

        var terrain = TerrainTransforms.create(VediaBlocks::stairsFor, VediaBlocks::slabFor);
        return registries.thenCompose(lookup -> {
            var ops = lookup.createSerializationContext(JsonOps.INSTANCE);
            JsonObject values = new JsonObject();
            JsonArray axe = new JsonArray();
            axe.add(BlockTransformData.CODEC.encodeStart(ops, stripping).getOrThrow());
            values.add(BlockTransformers.AXE.identifier().toString(), axe);
            terrain.forEach((key, rulesForTool) -> {
                JsonArray transforms = new JsonArray();
                for (BlockTransformData rule : rulesForTool) {
                    transforms.add(BlockTransformData.CODEC.encodeStart(ops, rule).getOrThrow());
                }
                values.add(key.identifier().toString(), transforms);
            });
            JsonObject dataMap = new JsonObject();
            dataMap.add("values", values);
            return DataProvider.saveStable(output, dataMap, path);
        });
    }

    @Override
    public String getName() {
        return "NeoForge Block Transformations";
    }
}
