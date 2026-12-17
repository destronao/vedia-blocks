package dev.ruizbuscato.client;

import dev.ruizbuscato.BlockVariant;
import dev.ruizbuscato.GranularLayerBlock;
import dev.ruizbuscato.VediaBlocks;
import dev.ruizbuscato.WoodVariant;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

import java.util.Optional;

/**
 * Generates block states and inventory models for both loaders.
 * Uses Minecraft's templates and delegates custom surface geometry to {@link SurfaceBlockModels}.
 */
public class VediaBlockModels extends FabricModelProvider {
    public VediaBlockModels(FabricPackOutput output) {
        super(output);
    }

    @Override
    public void generateBlockStateModels(BlockModelGenerators models) {
        for (WoodVariant wood : WoodVariant.ALL) {
            generateStairsModel(models, wood);
            generateSlabModel(models, wood);
            if (wood.hasFence()) {
                generateFenceModel(models, wood);
                generateFenceGateModel(models, wood);
                generateWallModel(models, wood);
            }
        }
        for (BlockVariant variant : BlockVariant.ALL) {
            if (variant.surfaceLayer() || variant == BlockVariant.FARMLAND || variant.isGlass()) {
                SurfaceBlockModels.generate(models, variant);
                continue;
            }

            TextureMapping textures = new TextureMapping()
                    .put(TextureSlot.SIDE, material(variant.sideTexture()))
                    .put(TextureSlot.TOP, material(variant.topTexture()))
                    .put(TextureSlot.BOTTOM, material(variant.bottomTexture()));

            generateStairsModel(models, VediaBlocks.stairsFor(variant), textures,
                    ModelTemplates.STAIRS_STRAIGHT, ModelTemplates.STAIRS_INNER, ModelTemplates.STAIRS_OUTER);
            if (variant.hasSlab()) {
                generateSlabModel(models, VediaBlocks.slabFor(variant), textures);
            }
        }
        for (Block material : GranularLayerBlock.MATERIALS) {
            generateLayerModels(models, material);
        }
    }

    /**
     * Generates models at increasing heights for sand and gravel, with a full cube at eight layers.
     */
    private void generateLayerModels(BlockModelGenerators models, Block material) {
        Block layer = VediaBlocks.layerFor(material);
        Material texture = material("minecraft:block/" + BuiltInRegistries.BLOCK.getKey(material).getPath());
        models.blockStateOutput.accept(MultiVariantGenerator.dispatch(layer)
                .with(PropertyDispatch.initial(GranularLayerBlock.LAYERS).generate(count -> {
                    int height = count * 2;
                    Identifier model;
                    if (count == GranularLayerBlock.MAX_LAYERS) {
                        model = ModelTemplates.CUBE_ALL.createWithSuffix(layer, "_height16",
                                new TextureMapping().put(TextureSlot.ALL, texture), models.modelOutput);
                    } else {
                        ModelTemplate template = new ModelTemplate(Optional.of(Identifier.withDefaultNamespace("block/snow_height" + height)),
                                Optional.of("_height" + height), TextureSlot.TEXTURE, TextureSlot.PARTICLE);
                        model = template.create(layer, new TextureMapping().put(TextureSlot.TEXTURE, texture)
                                .put(TextureSlot.PARTICLE, texture), models.modelOutput);
                    }
                    return BlockModelGenerators.plainVariant(model);
                })));
        models.registerSimpleItemModel(layer, ModelLocationUtils.getModelLocation(layer, "_height2"));
    }

    /**
     * Maps the wood's cut textures onto straight, inner, and outer stair models.
     */
    private void generateStairsModel(BlockModelGenerators models, WoodVariant wood) {
        Block stairs = VediaBlocks.stairsFor(wood);

        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.SIDE, material(wood.sideTexture()))
                .put(TextureSlot.TOP, material(wood.endTexture()))
                .put(TextureSlot.BOTTOM, material(wood.endTexture()))
                .put(TextureSlot.END, material(wood.cutEndTexture()))
                .put(TextureSlot.FRONT, material(wood.cutSideTexture()));

        generateStairsModel(models, stairs, textures, cutTemplate("cut_stairs", ""),
                cutTemplate("cut_inner_stairs", "_inner"), cutTemplate("cut_outer_stairs", "_outer"));
    }

    private void generateStairsModel(BlockModelGenerators models, Block stairs, TextureMapping textures,
                                     ModelTemplate straightTemplate, ModelTemplate innerTemplate,
                                     ModelTemplate outerTemplate) {
        Identifier straight = straightTemplate.create(stairs, textures, models.modelOutput);
        Identifier inner = innerTemplate.create(stairs, textures, models.modelOutput);
        Identifier outer = outerTemplate.create(stairs, textures, models.modelOutput);

        models.blockStateOutput.accept(BlockModelGenerators.createStairs(stairs,
                BlockModelGenerators.plainVariant(inner),
                BlockModelGenerators.plainVariant(straight),
                BlockModelGenerators.plainVariant(outer)));

        models.registerSimpleItemModel(stairs, straight);
    }

    private void generateSlabModel(BlockModelGenerators models, WoodVariant wood) {
        Material end = material(wood.endTexture());
        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.SIDE, material(wood.sideTexture()))
                .put(TextureSlot.TOP, end)
                .put(TextureSlot.BOTTOM, end);
        generateSlabModel(models, VediaBlocks.slabFor(wood), textures);
    }

    private void generateSlabModel(BlockModelGenerators models, Block slab, TextureMapping textures) {
        Identifier bottom = ModelTemplates.SLAB_BOTTOM.create(slab, textures, models.modelOutput);
        Identifier top = ModelTemplates.SLAB_TOP.create(slab, textures, models.modelOutput);
        Identifier full = ModelTemplates.CUBE_BOTTOM_TOP.createWithSuffix(slab, "_double", textures, models.modelOutput);

        models.blockStateOutput.accept(BlockModelGenerators.createSlab(slab,
                BlockModelGenerators.plainVariant(bottom),
                BlockModelGenerators.plainVariant(top),
                BlockModelGenerators.plainVariant(full)));
        models.registerSimpleItemModel(slab, bottom);
    }

    private void generateFenceModel(BlockModelGenerators models, WoodVariant wood) {
        Block fence = VediaBlocks.fenceFor(wood);
        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.TEXTURE, material(wood.sideTexture()));

        Identifier post = ModelTemplates.FENCE_POST.create(fence, textures, models.modelOutput);
        Identifier side = ModelTemplates.FENCE_SIDE.create(fence, textures, models.modelOutput);
        Identifier inventory = ModelTemplates.FENCE_INVENTORY.create(fence, textures, models.modelOutput);

        models.blockStateOutput.accept(BlockModelGenerators.createFence(
                fence,
                BlockModelGenerators.plainVariant(post),
                BlockModelGenerators.plainVariant(side)
        ));
        models.registerSimpleItemModel(fence, inventory);
    }

    private void generateFenceGateModel(BlockModelGenerators models, WoodVariant wood) {
        Block gate = VediaBlocks.fenceGateFor(wood);
        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.TEXTURE, material(wood.sideTexture()));

        Identifier open = ModelTemplates.FENCE_GATE_OPEN.create(gate, textures, models.modelOutput);
        Identifier closed = ModelTemplates.FENCE_GATE_CLOSED.create(gate, textures, models.modelOutput);
        Identifier openWall = ModelTemplates.FENCE_GATE_WALL_OPEN.create(gate, textures, models.modelOutput);
        Identifier closedWall = ModelTemplates.FENCE_GATE_WALL_CLOSED.create(gate, textures, models.modelOutput);

        models.blockStateOutput.accept(BlockModelGenerators.createFenceGate(
                gate,
                BlockModelGenerators.plainVariant(open),
                BlockModelGenerators.plainVariant(closed),
                BlockModelGenerators.plainVariant(openWall),
                BlockModelGenerators.plainVariant(closedWall),
                true
        ));
        models.registerSimpleItemModel(gate, closed);
    }

    /**
     * Generates the post, low and tall sides, and inventory model using the existing wood texture.
     */
    private void generateWallModel(BlockModelGenerators models, WoodVariant wood) {
        Block wall = VediaBlocks.wallFor(wood);
        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.WALL, material(wood.sideTexture()));

        Identifier post = ModelTemplates.WALL_POST.create(wall, textures, models.modelOutput);
        Identifier low = ModelTemplates.WALL_LOW_SIDE.create(wall, textures, models.modelOutput);
        Identifier tall = ModelTemplates.WALL_TALL_SIDE.create(wall, textures, models.modelOutput);
        Identifier inventory = ModelTemplates.WALL_INVENTORY.create(wall, textures, models.modelOutput);

        models.blockStateOutput.accept(BlockModelGenerators.createWall(wall,
                BlockModelGenerators.plainVariant(post),
                BlockModelGenerators.plainVariant(low),
                BlockModelGenerators.plainVariant(tall)));
        models.registerSimpleItemModel(wall, inventory);
    }

    private static ModelTemplate cutTemplate(String name, String suffix) {
        return new ModelTemplate(
                Optional.of(Identifier.fromNamespaceAndPath(
                        VediaBlocks.MOD_ID, "block/" + name)),
                suffix.isEmpty() ? Optional.empty() : Optional.of(suffix),
                TextureSlot.BOTTOM, TextureSlot.TOP, TextureSlot.SIDE, TextureSlot.FRONT, TextureSlot.END
        );
    }

    private static Material material(String textureId) {
        return new Material(Identifier.parse(textureId));
    }

    @Override
    public void generateItemModels(ItemModelGenerators models) {
    }
}