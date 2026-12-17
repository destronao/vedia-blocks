package dev.ruizbuscato.client;

import dev.ruizbuscato.VediaBlocks;
import dev.ruizbuscato.WoodVariant;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadAtlas;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.sprite.SpriteFinder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.Nullable;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;


/**
 * Uses the log's side sprite for stair risers in square groups with connected end grain.
 */
final class ConnectedLogStairs extends WrapperBlockStateModel {
    private final Block log;
    private final Identifier cut;
    private final Material.Baked side;
    private final SpriteFinder sprites;

    private ConnectedLogStairs(BlockStateModel model, Block log, Identifier cut, SpriteFinder sprites) {
        super(model);
        this.log = log;
        this.cut = cut;
        this.side = model.particleMaterial();
        this.sprites = sprites;
    }

    /**
     * Installs the model wrapper only for log ends with a tile-based CTM rule in the active packs.
     */
    static void register() {
        if (!FabricLoader.getInstance().isModLoaded("continuity")) {
            return;
        }

        PreparableModelLoadingPlugin.register(
                (state, executor) -> CompletableFuture.supplyAsync(() -> connectedEnds(state.resourceManager()), executor),
                (ends, context) -> {
                    Map<Block, WoodVariant> stairs = new HashMap<>();
                    for (WoodVariant wood : WoodVariant.ALL) {
                        Identifier end = Identifier.parse(wood.endTexture());
                        if (wood.cutSideTexture().startsWith(WoodVariant.NAMESPACE + ":") && ends.contains(end)) {
                            stairs.put(VediaBlocks.stairsFor(wood), wood);
                        }
                    }
                    if (stairs.isEmpty()) {
                        return;
                    }
                    context.modifyBlockModelAfterBake().register(ModelModifier.WRAP_LAST_PHASE, (model, bake) -> {
                        WoodVariant wood = stairs.get(bake.state().getBlock());
                        return wood == null ? model : new ConnectedLogStairs(model, wood.source(),
                                Identifier.parse(wood.cutSideTexture()), bake.baker().materials().spriteFinder(QuadAtlas.BLOCK));
                    });
                });
    }

    private static Set<Identifier> connectedEnds(ResourceManager resources) {
        Set<Identifier> ends = new HashSet<>();
        resources.listResources("optifine/ctm", id -> id.getPath().endsWith(".properties")).forEach((id, resource) -> {
            Properties properties = new Properties();
            try (var stream = resource.open()) {
                properties.load(stream);
            } catch (IOException | IllegalArgumentException exception) {
                LoggerFactory.getLogger(ConnectedLogStairs.class).debug("Cannot read CTM rule {}", id, exception);
                return;
            }
            if (!properties.getProperty("method", "ctm").strip().equals("ctm")
                    || !properties.getProperty("connect", "tile").strip().equals("tile")) {
                return;
            }
            for (String tile : properties.getProperty("matchTiles", "").strip().split("\\s+")) {
                Identifier name = Identifier.tryParse(tile);
                if (name != null && !name.getPath().isEmpty()) {
                    String path = name.getPath().replaceFirst("^textures/", "").replaceFirst("\\.png$", "");
                    ends.add(name.withPath(path.contains("/") ? path : "block/" + path));
                }
            }
        });
        return Set.copyOf(ends);
    }

    @Override
    public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state,
                          RandomSource random, Predicate<@Nullable Direction> cullTest) {
        if (level != null && pos != null && state != null
                && hasSquare((x, z) -> connects(level.getBlockState(pos.offset(x, 0, z)), state.getBlock()))) {
            emitter.pushTransform(this::replaceCut);
            try {
                super.emitQuads(emitter, level, pos, state, random, cullTest);
            } finally {
                emitter.popTransform();
            }
        } else {
            super.emitQuads(emitter, level, pos, state, random, cullTest);
        }
    }

    private boolean connects(BlockState neighbor, Block stair) {
        return neighbor.is(stair) || (neighbor.is(log) && neighbor.getValue(BlockStateProperties.AXIS) == Direction.Axis.Y);
    }

    /**
     * A 3 by 3 square also contains a complete 2 by 2 square at every member's position.
     */
    private static boolean hasSquare(NeighborCheck member) {
        for (int x = -1; x <= 1; x += 2) {
            if (!member.test(x, 0)) {
                continue;
            }
            for (int z = -1; z <= 1; z += 2) {
                if (member.test(0, z) && member.test(x, z)) {
                    return true;
                }
            }
        }
        return false;
    }

    @FunctionalInterface
    private interface NeighborCheck {
        boolean test(int x, int z);
    }

    private boolean replaceCut(MutableQuadView quad) {
        if (quad.atlas() != QuadAtlas.BLOCK) {
            return true;
        }
        TextureAtlasSprite original = sprites.find(quad);
        if (!original.contents().name().equals(cut)) {
            return true;
        }

        TextureAtlasSprite replacement = side.sprite();
        for (int i = 0; i < 4; i++) {
            float u = (quad.u(i) - original.getU0()) / (original.getU1() - original.getU0());
            float v = (quad.v(i) - original.getV0()) / (original.getV1() - original.getV0());
            quad.uv(i, replacement.getU(u), replacement.getV(v));
        }
        quad.postMaterialBake(side);
        return true;
    }
}
