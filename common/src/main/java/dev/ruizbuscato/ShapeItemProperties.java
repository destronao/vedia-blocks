package dev.ruizbuscato;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

import java.util.Map;

/**
 * Sets fuel and composting properties for compatible block items.
 * Slabs and stairs can have different burn times for the same material.
 */
public final class ShapeItemProperties {
    private static final ResourceKey<ContextIntProvider> COAL_SLAB_BURN_TIME = ResourceKey.create(
            Registries.CONTEXT_INT_PROVIDER, Identifier.fromNamespaceAndPath(WoodVariant.NAMESPACE, "cooking/time_coal_slab"));

    private static final Map<Block, ResourceKey<ContextIntProvider>> COMPOSTING = Map.of(
            Blocks.MANGROVE_ROOTS, ContextIntProviders.COMPOSTABLE_LOW,
            Blocks.MOSS_BLOCK, ContextIntProviders.COMPOSTABLE_MEDIUM,
            Blocks.PALE_MOSS_BLOCK, ContextIntProviders.COMPOSTABLE_MEDIUM,
            Blocks.HAY_BLOCK, ContextIntProviders.COMPOSTABLE_MEDIUM_HIGH,
            Blocks.RED_MUSHROOM_BLOCK, ContextIntProviders.COMPOSTABLE_MEDIUM_HIGH,
            Blocks.BROWN_MUSHROOM_BLOCK, ContextIntProviders.COMPOSTABLE_MEDIUM_HIGH,
            Blocks.NETHER_WART_BLOCK, ContextIntProviders.COMPOSTABLE_MEDIUM_HIGH,
            Blocks.WARPED_WART_BLOCK, ContextIntProviders.COMPOSTABLE_MEDIUM_HIGH
    );

    private ShapeItemProperties() {}

    /**
     * Applies the appropriate burn time for a combustible wood shape.
     */
    public static Item.Properties wood(Item.Properties properties, WoodVariant wood, boolean slab) {
        if (wood.source().defaultBlockState().ignitedByLava()) {
            properties.cookingFuel(slab ? ContextIntProviders.COOKING_TIME_WOOD_SLABS : ContextIntProviders.COOKING_TIME_WOOD_BLOCKS);
        }
        return properties;
    }

    /**
     * Applies composting or fuel values for materials supported by the catalog.
     */
    public static Item.Properties material(Item.Properties properties, BlockVariant variant, boolean slab) {
        var source = variant.source();
        var composting = COMPOSTING.get(source);
        if (composting != null) {
            properties.compostable(composting);
        }
        if (source == Blocks.MANGROVE_ROOTS) {
            properties.cookingFuel(slab ? ContextIntProviders.COOKING_TIME_WOOD_SLABS : ContextIntProviders.COOKING_TIME_ROOTS);
        } else if (source == Blocks.COAL_BLOCK) {
            properties.cookingFuel(slab ? COAL_SLAB_BURN_TIME : ContextIntProviders.COOKING_TIME_COAL_BLOCK);
        }
        return properties;
    }
}
