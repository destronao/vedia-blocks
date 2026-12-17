package dev.ruizbuscato;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.item.v1.BlockTransformerEvents;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.WoodType;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Fabric entry point. Registers blocks and items, sets up fire behavior and tool transforms,
 * and gives the data generator access to the registered catalog.
 */
public class VediaBlocks implements ModInitializer {
	public static final String MOD_ID = WoodVariant.NAMESPACE;

	private static final Map<WoodVariant, Block> WOOD_STAIRS = new LinkedHashMap<>();
	private static final Map<WoodVariant, Block> WOOD_SLABS = new LinkedHashMap<>();
	private static final Map<WoodVariant, Block> WOOD_FENCES = new LinkedHashMap<>();
	private static final Map<WoodVariant, Block> WOOD_FENCE_GATES = new LinkedHashMap<>();
	private static final Map<WoodVariant, Block> WOOD_WALLS = new LinkedHashMap<>();
	private static final Map<BlockVariant, Block> MATERIAL_STAIRS = new LinkedHashMap<>();
	private static final Map<BlockVariant, Block> MATERIAL_SLABS = new LinkedHashMap<>();
	private static final Map<Block, Block> GRANULAR_LAYERS = new LinkedHashMap<>();

	/**
	 * Registers shapes, copies fire values from the original materials, and enables tool interactions.
	 */
	@Override
	public void onInitialize() {
		for (WoodVariant wood : WoodVariant.ALL) {
			WOOD_STAIRS.put(wood, registerBlock(wood.stairsId(), wood.newShapeProperties(),
					properties -> new StairBlock(wood.source().defaultBlockState(), properties),
					ShapeItemProperties.wood(new Item.Properties(), wood, false)));
			WOOD_SLABS.put(wood, registerBlock(wood.slabId(), wood.newShapeProperties(), SlabBlock::new,
					ShapeItemProperties.wood(new Item.Properties(), wood, true)));
			if (wood.hasFence()) {
				WOOD_FENCES.put(wood, registerBlock(wood.fenceId(), wood.newProperties(), FenceBlock::new));
				WOOD_WALLS.put(wood, registerBlock(wood.wallId(), wood.newShapeProperties(), WallBlock::new));
				WOOD_FENCE_GATES.put(wood, registerBlock(wood.fenceGateId(), wood.newProperties(),
						properties -> new FenceGateBlock(WoodType.OAK, properties)));
			}
		}

		for (BlockVariant variant : BlockVariant.ALL) {
			MATERIAL_STAIRS.put(variant, registerBlock(variant.stairsId(), variant.newProperties(),
					properties -> TerrainShapes.stairs(variant, properties),
					ShapeItemProperties.material(new Item.Properties(), variant, false)));
			if (variant.hasSlab()) {
				MATERIAL_SLABS.put(variant, registerBlock(variant.slabId(), variant.newProperties(),
						properties -> TerrainShapes.slab(variant, properties),
						ShapeItemProperties.material(new Item.Properties(), variant, true)));
			}
		}

		for (Block material : GranularLayerBlock.MATERIALS) {
			GRANULAR_LAYERS.put(material, registerBlock(GranularLayerBlock.id(material), GranularLayerBlock.properties(material),
					properties -> new GranularLayerBlock(material, properties)));
		}

		forEachFireMaterial((block, source) -> {
			var fire = FlammableBlockRegistry.getDefaultInstance();
			var entry = fire.get(source);
			if (entry != null && (entry.getIgniteOdds() > 0 || entry.getBurnOdds() > 0)) {
				fire.add(block, entry.getIgniteOdds(), entry.getBurnOdds());
			}
		});

		WoodBlockStripping.register();
		var terrainTransforms = TerrainTransforms.create(VediaBlocks::stairsFor, VediaBlocks::slabFor);
		BlockTransformerEvents.MODIFY.register((key, entries, source, registries) -> {
			var additions = terrainTransforms.get(key);
			if (additions != null) {
				entries.addAll(additions);
			}
		});

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS)
				.register(tab -> {
					WOOD_STAIRS.values().forEach(stairs -> tab.accept(stairs.asItem()));
					WOOD_SLABS.values().forEach(slab -> tab.accept(slab.asItem()));
					WOOD_FENCES.values().forEach(fence -> tab.accept(fence.asItem()));
					WOOD_FENCE_GATES.values().forEach(gate -> tab.accept(gate.asItem()));
					WOOD_WALLS.values().forEach(wall -> tab.accept(wall.asItem()));
					MATERIAL_STAIRS.values().forEach(stairs -> tab.accept(stairs.asItem()));
					MATERIAL_SLABS.values().forEach(slab -> tab.accept(slab.asItem()));
					GRANULAR_LAYERS.values().forEach(layer -> tab.accept(layer.asItem()));
				});
	}

	public static Block stairsFor(WoodVariant wood) {
		return WOOD_STAIRS.get(wood);
	}

	public static Block slabFor(WoodVariant wood) {
		return WOOD_SLABS.get(wood);
	}

	/**
	 * Returns the registered wall for this variant, or {@code null} if it has no wall.
	 */
	public static Block wallFor(WoodVariant wood) {
		return WOOD_WALLS.get(wood);
	}

	/**
	 * Returns the registered fence for this variant, or {@code null} if it has no fence.
	 */
	public static Block fenceFor(WoodVariant wood) {
		return WOOD_FENCES.get(wood);
	}

	/**
	 * Returns the registered fence gate for this variant, or {@code null} if it has no fence gate.
	 */
	public static Block fenceGateFor(WoodVariant wood) {
		return WOOD_FENCE_GATES.get(wood);
	}

	public static Block stairsFor(BlockVariant variant) {
		return MATERIAL_STAIRS.get(variant);
	}

	public static Block slabFor(BlockVariant variant) {
		return MATERIAL_SLABS.get(variant);
	}

	/**
	 * Passes each shape and its original block to the consumer for flammability lookup.
	 */
	public static void forEachFireMaterial(BiConsumer<Block, Block> consumer) {
		for (WoodVariant wood : WoodVariant.ALL) {
			consumer.accept(stairsFor(wood), wood.source());
			consumer.accept(slabFor(wood), wood.source());
			if (wood.hasFence()) {
				consumer.accept(fenceFor(wood), wood.source());
				consumer.accept(fenceGateFor(wood), wood.source());
				consumer.accept(wallFor(wood), wood.source());
			}
		}
		for (BlockVariant variant : BlockVariant.ALL) {
			consumer.accept(stairsFor(variant), variant.source());
			if (variant.hasSlab()) {
				consumer.accept(slabFor(variant), variant.source());
			}
		}
	}

	public static Block layerFor(Block material) {
		return GRANULAR_LAYERS.get(material);
	}

	private static Block registerBlock(String path, BlockBehaviour.Properties properties,
	                                   Function<BlockBehaviour.Properties, Block> factory) {
		return registerBlock(path, properties, factory, new Item.Properties());
	}

	private static Block registerBlock(String path, BlockBehaviour.Properties properties,
	                                   Function<BlockBehaviour.Properties, Block> factory, Item.Properties itemProperties) {
		Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, path);
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);

		Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey,
				factory.apply(properties.setId(blockKey)));

		Registry.register(
				BuiltInRegistries.ITEM,
				itemKey,
				new BlockItem(block, itemProperties
						.setId(itemKey)
						.useBlockDescriptionPrefix())
		);

		return block;
	}

}