package dev.ruizbuscato.client;

import dev.ruizbuscato.BlockVariant;
import dev.ruizbuscato.GranularLayerBlock;
import dev.ruizbuscato.VediaBlocks;
import dev.ruizbuscato.WoodVariant;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.loot.IntLimit;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.LimitCount;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.BonusLevelTableCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchBlock;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Registers shared resource providers and NeoForge-specific data providers.
 * Running data generation on Fabric produces models, recipes, loot tables, tags, and data maps.
 */
public class VediaBlocksDataGenerator implements DataGeneratorEntrypoint {
	@Override
	public void onInitializeDataGenerator(FabricDataGenerator generator) {
		FabricDataGenerator.Pack pack = generator.createPack();
		pack.addProvider(VediaBlockModels::new);
		pack.addProvider(BlockRecipes::new);
		pack.addProvider(BlockDrops::new);
		pack.addProvider(BlockTagsProvider::new);
		pack.addProvider(NeoForgeTransformData::new);
		pack.addProvider(NeoForgeFlammabilityData::new);
	}

	/**
	 * Generates crafting recipes and their unlock criteria.
	 */
	private static class BlockRecipes extends FabricRecipeProvider {
		private static final Set<Block> STONECUTTING_MATERIALS = Set.of(
				Blocks.DRIPSTONE_BLOCK,
				Blocks.MAGMA_BLOCK,
				Blocks.OBSIDIAN,
				Blocks.CRYING_OBSIDIAN,
				Blocks.NETHERRACK,
				Blocks.BASALT,
				Blocks.SMOOTH_BASALT,
				Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS,
				Blocks.END_STONE,
				Blocks.QUARTZ_BRICKS,
				Blocks.SMOOTH_STONE,
				Blocks.CRACKED_STONE_BRICKS,
				Blocks.DEEPSLATE,
				Blocks.CRACKED_DEEPSLATE_BRICKS,
				Blocks.CRACKED_DEEPSLATE_TILES,
				Blocks.CUT_SANDSTONE,
				Blocks.CUT_RED_SANDSTONE,
				Blocks.COAL_BLOCK,
				Blocks.RAW_IRON_BLOCK,
				Blocks.RAW_COPPER_BLOCK,
				Blocks.RAW_GOLD_BLOCK,
				Blocks.TERRACOTTA
		);

		BlockRecipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(
				HolderLookup.Provider registries,
				BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements
		) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					for (Block material : GranularLayerBlock.MATERIALS) {
						layers(material);
					}
					for (WoodVariant wood : WoodVariant.ALL) {
						stairs(VediaBlocks.stairsFor(wood), wood.source());
						slab(RecipeCategory.BUILDING_BLOCKS, VediaBlocks.slabFor(wood), wood.source());
						if (wood.hasFence()) {
							wall(RecipeCategory.BUILDING_BLOCKS, VediaBlocks.wallFor(wood), wood.source());
							fenceBuilder(VediaBlocks.fenceFor(wood), Ingredient.of(wood.source()))
									.unlockedBy(getHasName(wood.source()), has(wood.source()))
									.save(output);
							fenceGateBuilder(VediaBlocks.fenceGateFor(wood), Ingredient.of(wood.source()))
									.unlockedBy(getHasName(wood.source()), has(wood.source()))
									.save(output);
						}
					}
					for (BlockVariant variant : BlockVariant.ALL) {
						if (variant == BlockVariant.FARMLAND) {
							continue;
						}
						Block source = variant.source();
						Block stairs = VediaBlocks.stairsFor(variant);
						boolean stonecutting = STONECUTTING_MATERIALS.contains(source)
								|| Blocks.DYED_TERRACOTTA.asList().contains(source);
						stairs(stairs, source);
						if (stonecutting) {
							stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, stairs, source);
						}
						if (variant.hasSlab()) {
							Block slab = VediaBlocks.slabFor(variant);
							slab(RecipeCategory.BUILDING_BLOCKS, slab, source);
							if (stonecutting) {
								stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, slab, source, 2);
							}
						}
					}
				}

				private void layers(Block material) {
					Block layer = VediaBlocks.layerFor(material);
					shapeless(RecipeCategory.BUILDING_BLOCKS, layer, GranularLayerBlock.MAX_LAYERS)
							.requires(material)
							.unlockedBy(getHasName(material), has(material))
							.save(output);
					shapeless(RecipeCategory.BUILDING_BLOCKS, material)
							.requires(layer, GranularLayerBlock.MAX_LAYERS)
							.unlockedBy(getHasName(layer), has(layer))
							.save(output, GranularLayerBlock.id(material) + "_recombine");
				}

				private void stairs(Block stairs, Block source) {
					shaped(RecipeCategory.BUILDING_BLOCKS, stairs, 4)
							.pattern("#  ")
							.pattern("## ")
							.pattern("###")
							.define('#', source)
							.unlockedBy(getHasName(source), has(source))
							.save(output);
				}
			};
		}
	}

	/**
	 * Generates block loot with special cases for Silk Touch, Fortune, and double slabs.
	 */
	private static class BlockDrops extends FabricBlockLootSubProvider {
		private static final Map<BlockVariant, BlockVariant> SOIL_DROPS = Map.of(
				BlockVariant.GRASS_BLOCK, BlockVariant.DIRT,
				BlockVariant.MYCELIUM, BlockVariant.DIRT,
				BlockVariant.PODZOL, BlockVariant.DIRT,
				BlockVariant.CRIMSON_NYLIUM, BlockVariant.NETHERRACK,
				BlockVariant.WARPED_NYLIUM, BlockVariant.NETHERRACK
		);

		BlockDrops(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			for (Block material : GranularLayerBlock.MATERIALS) {
				add(VediaBlocks.layerFor(material), this::layerDrops);
			}
			for (WoodVariant wood : WoodVariant.ALL) {
				dropSelf(VediaBlocks.stairsFor(wood));
				add(VediaBlocks.slabFor(wood), this::createSlabItemTable);
				if (wood.hasFence()) {
					dropSelf(VediaBlocks.fenceFor(wood));
					dropSelf(VediaBlocks.fenceGateFor(wood));
					dropSelf(VediaBlocks.wallFor(wood));
				}
			}
			for (BlockVariant variant : BlockVariant.ALL) {
				if (variant == BlockVariant.FARMLAND) {
					dropOther(VediaBlocks.stairsFor(variant), VediaBlocks.stairsFor(BlockVariant.DIRT));
					add(VediaBlocks.slabFor(variant), this::farmlandSlabDrops);
					continue;
				}
				BlockVariant soil = SOIL_DROPS.get(variant);
				if (soil != null) {
					add(VediaBlocks.stairsFor(variant), block ->
							createSingleItemTableWithSilkTouch(block, VediaBlocks.stairsFor(soil)));
					add(VediaBlocks.slabFor(variant), block -> slabDropsWithSilkTouch(block, VediaBlocks.slabFor(soil), 1));
					continue;
				}
				if (variant.source() == Blocks.SNOW_BLOCK || variant == BlockVariant.CLAY) {
					Item drop = variant == BlockVariant.CLAY ? Items.CLAY_BALL : Items.SNOWBALL;
					add(VediaBlocks.stairsFor(variant), block ->
							createSingleItemTableWithSilkTouch(block, drop, ContextIntProviders.exactly(3)));
					add(VediaBlocks.slabFor(variant), block -> slabDropsWithSilkTouch(block, drop, 2));
					continue;
				}
				if (variant.source() == Blocks.GRAVEL) {
					add(VediaBlocks.stairsFor(variant), block -> gravelDrops(block, false));
					add(VediaBlocks.slabFor(variant), block -> gravelDrops(block, true));
					continue;
				}
				if (variant.source() == Blocks.RED_MUSHROOM_BLOCK || variant.source() == Blocks.BROWN_MUSHROOM_BLOCK) {
					Item mushroom = variant.source() == Blocks.RED_MUSHROOM_BLOCK ? Items.RED_MUSHROOM : Items.BROWN_MUSHROOM;
					add(VediaBlocks.stairsFor(variant), block -> mushroomDrops(block, mushroom));
					add(VediaBlocks.slabFor(variant), block -> mushroomDrops(block, mushroom));
					continue;
				}
				if (variant.source() == Blocks.MUSHROOM_STEM || (variant.isGlass() && variant.source() != Blocks.TINTED_GLASS)) {
					dropWhenSilkTouch(VediaBlocks.stairsFor(variant));
					add(VediaBlocks.slabFor(variant), this::silkTouchSlabDrops);
					continue;
				}
				dropSelf(VediaBlocks.stairsFor(variant));
				if (variant.hasSlab()) {
					add(VediaBlocks.slabFor(variant), this::createSlabItemTable);
				}
			}
		}

		private LootTable.Builder slabDropsWithSilkTouch(Block slab, ItemLike drop, int singleCount) {
			var pieces = LootItem.lootTableItem(slab).when(hasSilkTouch())
					.apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(2)).when(isDoubleSlab(slab)));
			var fallback = LootItem.lootTableItem(drop);
			if (singleCount != 1) {
				fallback.apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(singleCount)));
			}
			fallback.apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(2 * singleCount)).when(isDoubleSlab(slab)));
			return LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ContextIntProviders.exactly(1))
					.add(pieces.otherwise(applyExplosionDecay(slab, fallback))));
		}

		/**
		 * Applies the flint chance. For gravel slabs, flint is available only from a double slab.
		 */
		private LootTable.Builder gravelDrops(Block block, boolean slab) {
			var flint = LootItem.lootTableItem(Items.FLINT).when(doesNotHaveSilkTouch());
			var pieces = LootItem.lootTableItem(block);
			if (slab) {
				flint.when(isDoubleSlab(block));
				pieces.apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(2)).when(isDoubleSlab(block)));
			}
			flint.when(BonusLevelTableCondition.bonusLevelFlatChance(enchantments.getOrThrow(Enchantments.FORTUNE),
					0.1F, 1.0F / 7.0F, 0.25F, 1.0F));
			return LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ContextIntProviders.exactly(1))
					.add(applyExplosionDecay(block, flint).otherwise(applyExplosionDecay(block, pieces))));
		}

		private LootItemCondition.Builder isDoubleSlab(Block slab) {
			return MatchBlock.blockMatches(blocks, slab, StatePropertiesPredicate.Builder.properties()
					.hasProperty(SlabBlock.TYPE, SlabType.DOUBLE));
		}

		/**
		 * Drops the number of layers in the broken block's state.
		 */
		private LootTable.Builder layerDrops(Block layer) {
			var item = LootItem.lootTableItem(layer);
			for (int count = 2; count <= GranularLayerBlock.MAX_LAYERS; count++) {
				item.apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(count))
						.when(MatchBlock.blockMatches(blocks, layer, StatePropertiesPredicate.Builder.properties()
								.hasProperty(GranularLayerBlock.LAYERS, count))));
			}
			return LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ContextIntProviders.exactly(1))
					.add(applyExplosionDecay(layer, item)));
		}

		/** Uses the vanilla mushroom cap roll once per broken block, including double slabs. */
		private LootTable.Builder mushroomDrops(Block block, Item mushroom) {
			var pieces = LootItem.lootTableItem(block).when(hasSilkTouch());
			if (block instanceof SlabBlock) {
				pieces.apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(2)).when(isDoubleSlab(block)));
			}
			var mushrooms = LootItem.lootTableItem(mushroom)
					.apply(SetItemCountFunction.setCount(ContextIntProviders.between(-6, 2)))
					.apply(LimitCount.limitCount(IntLimit.lowerBound(0)));
			return LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ContextIntProviders.exactly(1))
					.add(pieces.otherwise(applyExplosionDecay(block, mushrooms))));
		}

		private LootTable.Builder silkTouchSlabDrops(Block slab) {
			return LootTable.lootTable().withPool(LootPool.lootPool()
					.when(hasSilkTouch())
					.setRolls(ContextIntProviders.exactly(1))
					.add(LootItem.lootTableItem(slab)
							.apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(2))
									.when(MatchBlock.blockMatches(blocks, slab, StatePropertiesPredicate.Builder.properties()
											.hasProperty(SlabBlock.TYPE, SlabType.DOUBLE))))));
		}

		private LootTable.Builder farmlandSlabDrops(Block slab) {
			return LootTable.lootTable().withPool(LootPool.lootPool()
					.setRolls(ContextIntProviders.exactly(1))
					.add(applyExplosionDecay(slab, LootItem.lootTableItem(VediaBlocks.slabFor(BlockVariant.DIRT))
							.apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(2))
									.when(MatchBlock.blockMatches(blocks, slab, StatePropertiesPredicate.Builder.properties()
											.hasProperty(SlabBlock.TYPE, SlabType.DOUBLE)))))));
		}
	}

	/**
	 * Adds shapes to the tags used for tools, connections, crops, and other vanilla behavior.
	 */
	private static class BlockTagsProvider extends TagsProvider<Block> {
		BlockTagsProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, Registries.BLOCK, registries);
		}

		@Override
		protected void addTags(HolderLookup.Provider registries) {
			var axe = tag(BlockTags.MINEABLE_WITH_AXE);
			var woodenSlabs = tag(BlockTags.WOODEN_SLABS);
			var woodenFences = tag(BlockTags.WOODEN_FENCES);
			var fenceGates = tag(BlockTags.FENCE_GATES);
			var walls = tag(BlockTags.WALLS);
			for (WoodVariant wood : WoodVariant.ALL) {
				var key = VediaBlocks.slabFor(wood).builtInRegistryHolder().key();
				axe.add(key);
				axe.add(VediaBlocks.stairsFor(wood).builtInRegistryHolder().key());
				woodenSlabs.add(key);
				if (wood.hasFence()) {
					woodenFences.add(VediaBlocks.fenceFor(wood).builtInRegistryHolder().key());
					fenceGates.add(VediaBlocks.fenceGateFor(wood).builtInRegistryHolder().key());
					var wall = VediaBlocks.wallFor(wood).builtInRegistryHolder().key();
					walls.add(wall);
					axe.add(wall);
				}
			}

			for (BlockVariant variant : BlockVariant.ALL) {
				addVariantTags(variant, VediaBlocks.stairsFor(variant));
				if (variant.hasSlab()) {
					addVariantTags(variant, VediaBlocks.slabFor(variant));
				}
			}

			var convertibleToMud = tag(BlockTags.CONVERTIBLE_TO_MUD);
			for (BlockVariant soil : List.of(BlockVariant.DIRT, BlockVariant.COARSE_DIRT, BlockVariant.ROOTED_DIRT)) {
				convertibleToMud.add(VediaBlocks.stairsFor(soil).builtInRegistryHolder().key(),
						VediaBlocks.slabFor(soil).builtInRegistryHolder().key());
			}

			var shovel = tag(BlockTags.MINEABLE_WITH_SHOVEL);
			for (Block material : GranularLayerBlock.MATERIALS) {
				shovel.add(VediaBlocks.layerFor(material).builtInRegistryHolder().key());
			}

			var farmlandStairs = VediaBlocks.stairsFor(BlockVariant.FARMLAND).builtInRegistryHolder().key();
			var farmlandSlab = VediaBlocks.slabFor(BlockVariant.FARMLAND).builtInRegistryHolder().key();
			tag(BlockTags.SUPPORTS_CROPS).add(farmlandStairs, farmlandSlab);
			tag(BlockTags.GROWS_CROPS).add(farmlandStairs, farmlandSlab);

			var soulSandStairs = VediaBlocks.stairsFor(BlockVariant.SOUL_SAND).builtInRegistryHolder().key();
			var soulSandSlab = VediaBlocks.slabFor(BlockVariant.SOUL_SAND).builtInRegistryHolder().key();
			var soulSoilStairs = VediaBlocks.stairsFor(BlockVariant.SOUL_SOIL).builtInRegistryHolder().key();
			var soulSoilSlab = VediaBlocks.slabFor(BlockVariant.SOUL_SOIL).builtInRegistryHolder().key();
			tag(BlockTags.SOUL_SPEED_BLOCKS).add(soulSandStairs, soulSandSlab, soulSoilStairs, soulSoilSlab);
		}

		private void addVariantTags(BlockVariant variant, Block block) {
			var key = block.builtInRegistryHolder().key();
			Block source = variant.source();
			if (source == Blocks.END_STONE || source == Blocks.OBSIDIAN || source == Blocks.CRYING_OBSIDIAN) {
				tag(BlockTags.DRAGON_IMMUNE).add(key);
			}
			var tool = variant.miningTool();
			if (tool != null) {
				tag(tool).add(key);
			}
			var level = variant.miningLevel();
			if (level != null) {
				tag(level).add(key);
			}
		}
	}
}
