package dev.ruizbuscato.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.math.Quadrant;
import dev.ruizbuscato.BlockVariant;
import dev.ruizbuscato.VediaBlocks;
import net.minecraft.client.color.item.GrassColorSource;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.blockstates.BlockModelDefinitionGenerator;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.SnowyBlock;
import net.minecraft.world.level.block.StairBlock;

/**
 * Generates quadrant-based models for terrain, farmland, snowy grass, and glass.
 * Upside-down stair geometry is rotated before textures are assigned.
 */
final class SurfaceBlockModels {
    private static final int ALL_QUARTERS = 0b1111;
    private static final int STRAIGHT_STEP = 0b1010;
    private static final int INNER_STEP = 0b1110;
    private static final int OUTER_STEP = 0b1000;

    static void generate(BlockModelGenerators models, BlockVariant variant) {
        generateStairs(models, variant);

        if (variant.hasSlab()) {
            Block slab = VediaBlocks.slabFor(variant);
            Identifier lower = upload(models, slab, "", variant, ALL_QUARTERS, 0, "block");
            Identifier upper = upload(models, slab, "_top", variant, 0, ALL_QUARTERS, "block");
            Identifier full = upload(models, slab, "_double", variant, ALL_QUARTERS, ALL_QUARTERS, "block");
            BlockModelDefinitionGenerator states = BlockModelGenerators.createSlab(slab,
                    BlockModelGenerators.plainVariant(lower), BlockModelGenerators.plainVariant(upper),
                    BlockModelGenerators.plainVariant(full));
            models.blockStateOutput.accept(withSurfaceState(states, variant));
            registerItem(models, slab, lower, variant);
        }
    }

    /**
     * Selects straight, inner, and outer models based on the stair half and orientation.
     */
    private static void generateStairs(BlockModelGenerators models, BlockVariant variant) {
        Block stairs = VediaBlocks.stairsFor(variant);
        Identifier straight = upload(models, stairs, "", variant, ALL_QUARTERS, STRAIGHT_STEP, "stairs");
        Identifier inner = upload(models, stairs, "_inner", variant, ALL_QUARTERS, INNER_STEP, "stairs");
        Identifier outer = upload(models, stairs, "_outer", variant, ALL_QUARTERS, OUTER_STEP, "stairs");
        BlockModelDefinitionGenerator states = BlockModelGenerators.createStairs(stairs,
                BlockModelGenerators.plainVariant(inner), BlockModelGenerators.plainVariant(straight),
                BlockModelGenerators.plainVariant(outer));
        if (variant.surfaceLayer() || variant.hasRecessedTop()) {
            states = ((MultiVariantGenerator) states).with(model -> model.modelState().x() == Quadrant.R180
                    ? model.withModel(model.modelLocation().withSuffix("_inverted")).withXRot(Quadrant.R0) : model);
        }
        models.blockStateOutput.accept(withSurfaceState(states, variant));
        registerItem(models, stairs, straight, variant);
    }

    /**
     * Adds a model suffix for snowy terrain or fully hydrated farmland.
     */
    private static BlockModelDefinitionGenerator withSurfaceState(BlockModelDefinitionGenerator states, BlockVariant variant) {
        if (variant.hasSnowySurface()) {
            return ((MultiVariantGenerator) states).with(PropertyDispatch.modify(SnowyBlock.SNOWY)
                    .generate(snowy -> model -> snowy ? model.withModel(model.modelLocation().withSuffix("_snowy")) : model));
        }
        if (variant != BlockVariant.FARMLAND) {
            return states;
        }
        return ((MultiVariantGenerator) states).with(PropertyDispatch.modify(FarmlandBlock.MOISTURE)
                .generate(moisture -> model -> moisture == FarmlandBlock.MAX_MOISTURE
                        ? model.withModel(model.modelLocation().withSuffix("_moist")) : model));
    }

    private static void registerItem(BlockModelGenerators models, Block block, Identifier id, BlockVariant variant) {
        if (variant == BlockVariant.GRASS_BLOCK) {
            models.itemModelOutput.accept(block.asItem(), ItemModelUtils.tintedModel(id, new GrassColorSource()));
        } else {
            models.registerSimpleItemModel(block, id);
        }
    }

    private static Identifier upload(BlockModelGenerators models, Block block, String suffix, BlockVariant variant,
                                     int lower, int upper, String parent) {
        Identifier id = ModelLocationUtils.getModelLocation(block, suffix);
        int[] layers = { lower, upper };
        upload(models, id, variant, layers, parent, false);
        if (block instanceof StairBlock && (variant.surfaceLayer() || variant.hasRecessedTop())) {
            upload(models, id.withSuffix("_inverted"), variant, layers, parent, true);
        }
        return id;
    }

    private static void upload(BlockModelGenerators models, Identifier id, BlockVariant variant, int[] layers,
                               String parent, boolean inverted) {
        models.modelOutput.accept(id, () -> createModel(variant, layers, parent, inverted, Surface.DRY));
        if (variant == BlockVariant.FARMLAND) {
            models.modelOutput.accept(id.withSuffix("_moist"),
                    () -> createModel(variant, layers, parent, inverted, Surface.MOIST));
        } else if (variant.hasSnowySurface()) {
            models.modelOutput.accept(id.withSuffix("_snowy"),
                    () -> createModel(variant, layers, parent, inverted, Surface.SNOWY));
        }
    }

    private enum Surface { DRY, MOIST, SNOWY }

    /**
     * Builds a model from per-layer occupancy masks and the terrain textures.
     */
    private static JsonObject createModel(BlockVariant variant, int[] layers, String parent, boolean inverted, Surface surface) {
        boolean snowy = surface == Surface.SNOWY;
        boolean tintedGrass = variant == BlockVariant.GRASS_BLOCK && !snowy;
        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:block/" + parent);

        JsonObject textures = new JsonObject();
        boolean forceTranslucent = variant.isGlass() && variant.source() != Blocks.TINTED_GLASS;
        addTexture(textures, "bottom", variant.bottomTexture(), forceTranslucent);
        String top = switch (surface) {
            case DRY -> variant.topTexture();
            case MOIST -> "minecraft:block/farmland_moist";
            case SNOWY -> "minecraft:block/grass_block_top";
        };
        String side = snowy ? "minecraft:block/grass_block_snow" : variant.sideTexture();
        addTexture(textures, "top", top, forceTranslucent);
        addTexture(textures, "side", side, forceTranslucent);
        addTexture(textures, "particle", snowy ? variant.bottomTexture() : side, forceTranslucent);
        if (tintedGrass) {
            textures.addProperty("overlay", "minecraft:block/grass_block_side_overlay");
        }
        model.add("textures", textures);

        JsonArray elements = new JsonArray();
        for (int layer = 0; layer < layers.length; layer++) {
            for (int z = 0; z < 2; z++) {
                for (int x = 0; x < 2; x++) {
                    if (occupied(layers, x, layer, z)) {
                        addQuarter(elements, layers, x, layer, z, variant, inverted, tintedGrass);
                    }
                }
            }
        }
        model.add("elements", elements);
        return model;
    }

    private static void addTexture(JsonObject textures, String name, String sprite, boolean forceTranslucent) {
        if (forceTranslucent) {
            JsonObject material = new JsonObject();
            material.addProperty("sprite", sprite);
            material.addProperty("force_translucent", true);
            textures.add(name, material);
        } else {
            textures.addProperty(name, sprite);
        }
    }

    /**
     * Emits only the exposed faces of a quadrant. For inverted models, remaps faces and UVs to keep grass or nylium
     * on the top edge and dirt or netherrack on the underside.
     */
    private static void addQuarter(JsonArray elements, int[] layers, int x, int layer, int z,
                                   BlockVariant variant, boolean inverted, boolean tintedGrass) {
        boolean exposedTop = !occupied(layers, x, layer + 1, z);
        boolean recessed = variant.hasRecessedTop();
        int bottom = layer * 8 + (recessed && inverted && layer == 0 ? 1 : 0);
        int top = (layer + 1) * 8 - (recessed && !inverted && exposedTop ? 1 : 0);
        JsonObject faces = new JsonObject();
        JsonObject overlay = new JsonObject();
        JsonObject riserBase = new JsonObject();
        for (Direction direction : Direction.values()) {
            int nx = x + direction.getStepX();
            int ny = layer + direction.getStepY();
            int nz = z + direction.getStepZ();
            if (occupied(layers, nx, ny, nz)) {
                if (recessed && !inverted && layer == 0 && !exposedTop && direction.getAxis().isHorizontal()
                        && !occupied(layers, nx, 1, nz)) {
                    int u = sideU(direction, x, z);
                    riserBase.add(direction.getName(), face(direction, false, "#side", values(u, 8, u + 8, 9), false));
                }
                continue;
            }

            Direction modelFace = inverted && direction.getAxis() != Direction.Axis.X ? direction.getOpposite() : direction;
            String name = modelFace.getName();
            boolean boundary = outside(nx) || outside(ny) || outside(nz);
            if (!direction.getAxis().isHorizontal()) {
                boolean upperFace = direction == Direction.UP;
                boolean surface = upperFace != inverted;
                boolean cull = boundary && (upperFace ? top == 16 : bottom == 0);
                faces.add(name, face(modelFace, cull, surface ? "#top" : "#bottom", null, surface && tintedGrass));
            } else {
                int u = sideU(modelFace, x, inverted ? 1 - z : z);
                int v = variant.isGlass() ? 16 - top : exposedTop ? 0 : 8;
                int vEnd = v + 8;
                if (inverted) {
                    v = bottom;
                    vEnd = top;
                } else if (recessed && exposedTop) {
                    v = 1;

                }
                JsonArray uv = values(u, v, u + 8, vEnd);
                faces.add(name, face(modelFace, boundary, "#side", uv, false));
                if (tintedGrass && (inverted ? layer == 0 : exposedTop)) {
                    overlay.add(name, face(modelFace, boundary, "#overlay", uv, true));
                }
            }
        }
        elements.add(element(x, bottom, top, z, faces, inverted));
        if (!overlay.isEmpty()) {
            elements.add(element(x, bottom, top, z, overlay, inverted));
        }
        if (!riserBase.isEmpty()) {
            elements.add(element(x, 7, 8, z, riserBase, false));
        }
    }

    private static int sideU(Direction direction, int x, int z) {
        return switch (direction) {
            case NORTH -> (1 - x) * 8;
            case SOUTH -> x * 8;
            case WEST -> z * 8;
            case EAST -> (1 - z) * 8;
            default -> throw new IllegalStateException("Expected a horizontal face");
        };
    }

    private static boolean occupied(int[] layers, int x, int y, int z) {
        return !outside(x) && !outside(y) && !outside(z) && (layers[y] & (1 << (x + 2 * z))) != 0;
    }

    private static boolean outside(int coordinate) {
        return coordinate < 0 || coordinate >= 2;
    }

    private static JsonObject face(Direction direction, boolean boundary, String texture, JsonArray uv, boolean tint) {
        JsonObject face = new JsonObject();
        face.addProperty("texture", texture);
        if (boundary) {
            face.addProperty("cullface", direction.getName());
        }
        if (uv != null) {
            face.add("uv", uv);
        }
        if (tint) {
            face.addProperty("tintindex", 0);
        }
        return face;
    }

    /**
     * Converts the local quadrant to model coordinates, baking the rotation into upside-down stair geometry.
     */
    private static JsonObject element(int x, int bottom, int top, int z, JsonObject faces, boolean inverted) {
        if (inverted) {
            int oldBottom = bottom;
            bottom = 16 - top;
            top = 16 - oldBottom;
            z = 1 - z;
        }
        JsonObject element = new JsonObject();
        element.add("from", values(x * 8, bottom, z * 8));
        element.add("to", values(x * 8 + 8, top, z * 8 + 8));
        element.add("faces", faces);
        return element;
    }

    private static JsonArray values(int... coordinates) {
        JsonArray array = new JsonArray();
        for (int coordinate : coordinates) {
            array.add(coordinate);
        }
        return array;
    }
}
