package dev.ruizbuscato.client;

import com.google.gson.JsonObject;
import dev.ruizbuscato.VediaBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

/**
 * Serializes ignition and burn odds from the corresponding vanilla blocks for NeoForge.
 */
final class NeoForgeFlammabilityData implements DataProvider {
    private final Path path;

    NeoForgeFlammabilityData(FabricPackOutput output) {
        path = output.getOutputFolder(PackOutput.Target.DATA_PACK).resolve("neoforge/data_maps/block/flammable.json");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        var fire = FlammableBlockRegistry.getDefaultInstance();
        JsonObject values = new JsonObject();
        VediaBlocks.forEachFireMaterial((block, source) -> {
            var entry = fire.get(source);
            if (entry != null && (entry.getIgniteOdds() > 0 || entry.getBurnOdds() > 0)) {
                JsonObject odds = new JsonObject();
                odds.addProperty("ignite_odds", entry.getIgniteOdds());
                odds.addProperty("burn_odds", entry.getBurnOdds());
                values.add(BuiltInRegistries.BLOCK.getKey(block).toString(), odds);
            }
        });
        JsonObject dataMap = new JsonObject();
        dataMap.add("values", values);
        return DataProvider.saveStable(output, dataMap, path);
    }

    @Override
    public String getName() {
        return "NeoForge Flammability";
    }
}
