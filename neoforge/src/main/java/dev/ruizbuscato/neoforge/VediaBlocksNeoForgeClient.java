package dev.ruizbuscato.neoforge;

import dev.ruizbuscato.BlockVariant;
import dev.ruizbuscato.WoodVariant;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

import java.util.List;

/**
 * NeoForge client event subscriber that applies biome tinting to grass shapes.
 */
@EventBusSubscriber(modid = "vedia_blocks", value = Dist.CLIENT)
public final class VediaBlocksNeoForgeClient {
    @SubscribeEvent
    public static void registerBlockTints(RegisterColorHandlersEvent.BlockTintSources event) {
        BlockVariant grass = BlockVariant.GRASS_BLOCK;
        event.register(List.of(BlockTintSources.grassBlock()),
                BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(WoodVariant.NAMESPACE, grass.stairsId())),
                BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(WoodVariant.NAMESPACE, grass.slabId())));
    }
}
