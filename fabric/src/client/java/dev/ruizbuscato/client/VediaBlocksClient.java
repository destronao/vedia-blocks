package dev.ruizbuscato.client;

import dev.ruizbuscato.BlockVariant;
import dev.ruizbuscato.VediaBlocks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSources;

import java.util.List;

/**
 * Fabric client entry point for registering tints on grass shapes.
 */
public class VediaBlocksClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ConnectedLogStairs.register();
		BlockColorRegistry.register(List.of(BlockTintSources.grassBlock()),
				VediaBlocks.stairsFor(BlockVariant.GRASS_BLOCK), VediaBlocks.slabFor(BlockVariant.GRASS_BLOCK));
	}
}