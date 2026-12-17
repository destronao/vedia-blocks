package dev.ruizbuscato.neoforge;

import dev.ruizbuscato.BlockVariant;
import dev.ruizbuscato.GranularLayerBlock;
import dev.ruizbuscato.ShapeItemProperties;
import dev.ruizbuscato.TerrainShapes;
import dev.ruizbuscato.TerrainVegetation;
import dev.ruizbuscato.WoodVariant;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * NeoForge entry point. Registers blocks and items from the shared catalogs, adds them to the
 * creative tab, and lets shaped soul soil participate in basalt formation.
 */
@Mod("vedia_blocks")
public class VediaBlocksNeoForge {
    private static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(WoodVariant.NAMESPACE);
    private static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(WoodVariant.NAMESPACE);

    /**
     * Registers the catalog's shapes and subscribes their event handlers to the mod event bus.
     */
    public VediaBlocksNeoForge(IEventBus modBus) {
        for (WoodVariant wood : WoodVariant.ALL) {
            DeferredBlock<StairBlock> stairs = BLOCKS.registerBlock(
                    wood.stairsId(),
                    properties -> new StairBlock(wood.source().defaultBlockState(), properties),
                    wood::newShapeProperties
            );
            ITEMS.registerSimpleBlockItem(stairs, properties -> ShapeItemProperties.wood(properties, wood, false));

            DeferredBlock<SlabBlock> slab = BLOCKS.registerBlock(
                    wood.slabId(),
                    SlabBlock::new, wood::newShapeProperties
            );
            ITEMS.registerSimpleBlockItem(slab, properties -> ShapeItemProperties.wood(properties, wood, true));

            if (wood.hasFence()) {
                DeferredBlock<FenceBlock> fence = BLOCKS.registerBlock(
                        wood.fenceId(),
                        FenceBlock::new, wood::newProperties
                );
                ITEMS.registerSimpleBlockItem(fence);

                DeferredBlock<FenceGateBlock> gate = BLOCKS.registerBlock(
                        wood.fenceGateId(),
                        properties -> wood.strippedVariant() == null
                                ? new FenceGateBlock(WoodType.OAK, properties)
                                : new StrippableFenceGateBlock(properties),
                        wood::newProperties
                );
                ITEMS.registerSimpleBlockItem(gate);

                DeferredBlock<WallBlock> wall = BLOCKS.registerBlock(wood.wallId(), WallBlock::new, wood::newShapeProperties);
                ITEMS.registerSimpleBlockItem(wall);
            }
        }

        for (BlockVariant variant : BlockVariant.ALL) {
            DeferredBlock<StairBlock> stairs = BLOCKS.registerBlock(variant.stairsId(),
                    properties -> TerrainShapes.stairs(variant, properties),
                    variant::newProperties);
            ITEMS.registerSimpleBlockItem(stairs, properties -> ShapeItemProperties.material(properties, variant, false));

            if (variant.hasSlab()) {
                DeferredBlock<SlabBlock> slab = BLOCKS.registerBlock(
                        variant.slabId(), properties -> TerrainShapes.slab(variant, properties), variant::newProperties);
                ITEMS.registerSimpleBlockItem(slab, properties -> ShapeItemProperties.material(properties, variant, true));
            }
        }

        for (Block material : GranularLayerBlock.MATERIALS) {
            var layer = BLOCKS.registerBlock(GranularLayerBlock.id(material),
                    properties -> new GranularLayerBlock(material, properties),
                    () -> GranularLayerBlock.properties(material));
            ITEMS.registerSimpleBlockItem(layer);
        }

        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(this::addCreativeTabContents);
        modBus.addListener(this::registerBasaltInteraction);
    }

    /**
     * Enables basalt formation over shaped soul soil when lava touches blue ice.
     */
    private void registerBasaltInteraction(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> FluidInteractionRegistry.addInteraction(NeoForgeMod.LAVA_TYPE.value(),
                new FluidInteractionRegistry.InteractionInformation((level, lavaPos, neighbor, fluid) -> {
                    var base = level.getBlockState(lavaPos.below());
                    return !base.is(Blocks.SOUL_SOIL)
                            && TerrainVegetation.baseSoil(base).is(Blocks.SOUL_SOIL)
                            && level.getBlockState(neighbor).is(Blocks.BLUE_ICE);
                }, Blocks.BASALT.defaultBlockState())));
    }

    private void addCreativeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.BUILDING_BLOCKS)) {
            ITEMS.getEntries().forEach(item -> event.accept(item.get()));
        }
    }
}
