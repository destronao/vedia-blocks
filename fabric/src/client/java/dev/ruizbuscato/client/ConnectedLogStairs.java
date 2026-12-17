package dev.ruizbuscato.client;

import dev.ruizbuscato.VediaBlocks;
import dev.ruizbuscato.WoodVariant;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableMesh;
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
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

/**
 * Selects the texture of exposed vertical faces in connected log groups.
 */
final class ConnectedLogStairs extends WrapperBlockStateModel {
    private static final float EPSILON = MutableQuadView.CULL_FACE_EPSILON;
    private static final float CENTER_HALF_WIDTH = 0.5F;
    private static final float QUARTER_CENTER = 0.25F;
    private static final float BARK_BORDER_U = 1F / 16F;
    private static final float SEAM_PROBE = 1F / 32F;

    private final Block log;
    private final Block stair;
    private final Block slab;
    private final Identifier side;
    private final Material.Baked cut;
    private final Material.Baked strippedCut;
    private final Material.Baked strippedSide;
    private final SpriteFinder sprites;

    private ConnectedLogStairs(BlockStateModel model, WoodVariant wood, Material.Baked cut,
                               Material.Baked strippedCut, Material.Baked strippedSide, SpriteFinder sprites) {
        super(model);
        this.log = wood.source();
        this.stair = VediaBlocks.stairsFor(wood);
        this.slab = VediaBlocks.slabFor(wood);
        this.side = Identifier.parse(wood.sideTexture());
        this.cut = cut;
        this.strippedCut = strippedCut;
        this.strippedSide = strippedSide;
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
                    Map<Block, WoodVariant> shapes = new HashMap<>();
                    for (WoodVariant wood : WoodVariant.ALL) {
                        Identifier end = Identifier.parse(wood.endTexture());
                        if (wood.cutSideTexture().startsWith(WoodVariant.NAMESPACE + ":") && ends.contains(end)) {
                            shapes.put(wood.source(), wood);
                            shapes.put(VediaBlocks.stairsFor(wood), wood);
                            shapes.put(VediaBlocks.slabFor(wood), wood);
                        }
                    }
                    if (shapes.isEmpty()) {
                        return;
                    }
                    context.modifyBlockModelAfterBake().register(ModelModifier.WRAP_LAST_PHASE, (model, bake) -> {
                        BlockState state = bake.state();
                        WoodVariant wood = shapes.get(state.getBlock());
                        if (wood == null || (state.is(wood.source())
                                && state.getValue(BlockStateProperties.AXIS) != Direction.Axis.Y)) {
                            return model;
                        }

                        WoodVariant stripped = wood.strippedVariant();
                        WoodVariant interior = stripped != null ? stripped : wood;
                        var materials = bake.baker().materials();
                        Material.Baked strippedSide = materials.get(new Material(Identifier.parse(interior.sideTexture())), wood::stairsId);
                        Material.Baked strippedCut = materials.get(new Material(Identifier.parse(interior.cutSideTexture())), wood::stairsId);
                        Material.Baked cut = materials.get(new Material(Identifier.parse(wood.cutSideTexture())), wood::stairsId);
                        return new ConnectedLogStairs(model, wood, cut, strippedCut, strippedSide,
                                materials.spriteFinder(QuadAtlas.BLOCK));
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
        if (level == null || pos == null) {
            super.emitQuads(emitter, level, pos, state, random, cullTest);
            return;
        }
        Square square = findSquareAt(level, pos);
        Map<Direction, Square> edgeSquares = square == null ? findAdjacentSquares(level, pos) : Map.of();
        if (square == null && edgeSquares.isEmpty()) {
            super.emitQuads(emitter, level, pos, state, random, cullTest);
            return;
        }

        FragmentBuffer fragments = new FragmentBuffer();
        emitter.pushTransform(quad -> replaceVerticalFace(quad, level, pos,
                square == null ? edgeSquares.get(quad.lightFace()) : square, fragments));
        try {
            super.emitQuads(emitter, level, pos, state, random, cullTest);
        } finally {
            emitter.popTransform();
        }
        fragments.emitTo(emitter);
    }

    private @Nullable Square findSquareAt(BlockAndTintGetter level, BlockPos pos) {
        return findSquare((x, z) -> connects(level.getBlockState(pos.offset(x, 0, z))));
    }

    /** Resolves a wall just outside the square using the square of the lower tread against it. */
    private Map<Direction, Square> findAdjacentSquares(BlockAndTintGetter level, BlockPos pos) {
        Map<Direction, Square> squares = new EnumMap<>(Direction.class);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos neighborPos = pos.relative(direction);
            BlockState neighbor = level.getBlockState(neighborPos);
            if (!neighbor.is(stair) && !neighbor.is(slab)) {
                continue;
            }
            Square square = findSquareAt(level, neighborPos);
            if (square != null) {
                squares.put(direction, new Square(square.centerX() + direction.getStepX(),
                        square.centerZ() + direction.getStepZ()));
            }
        }
        return squares;
    }

    private boolean connects(BlockState neighbor) {
        return neighbor.is(stair) || neighbor.is(slab)
                || (neighbor.is(log) && neighbor.getValue(BlockStateProperties.AXIS) == Direction.Axis.Y);
    }

    /** Finds the largest nearby end-grain square, including a 3 by 3 square with a hollow center. */
    private static @Nullable Square findSquare(NeighborCheck member) {
        boolean west = member.test(-1, 0);
        boolean east = member.test(1, 0);
        boolean north = member.test(0, -1);
        boolean south = member.test(0, 1);
        if ((west ? 1 : 0) + (east ? 1 : 0) + (north ? 1 : 0) + (south ? 1 : 0) < 2) {
            return null;
        }

        for (int x = -2; x <= 0; x++) {
            for (int z = -2; z <= 0; z++) {
                if (hasPerimeter(member, x, z)) {
                    return new Square(x + 1.5F, z + 1.5F);
                }
            }
        }

        for (int x = -1; x <= 1; x += 2) {
            if (x < 0 ? !west : !east) {
                continue;
            }
            for (int z = -1; z <= 1; z += 2) {
                if ((z < 0 ? north : south) && member.test(x, z)) {
                    return new Square(x < 0 ? 0F : 1F, z < 0 ? 0F : 1F);
                }
            }
        }
        return null;
    }

    private static boolean hasPerimeter(NeighborCheck member, int minX, int minZ) {
        for (int x = 0; x < 3; x++) {
            if (!member.test(minX + x, minZ) || !member.test(minX + x, minZ + 2)) {
                return false;
            }
        }
        return member.test(minX, minZ + 1) && member.test(minX + 2, minZ + 1);
    }

    @FunctionalInterface
    private interface NeighborCheck {
        boolean test(int x, int z);
    }

    /** Models the nested square growth rings in the horizontal plane of the group. */
    private record Square(float centerX, float centerZ) {
        boolean ringsCross(Direction.Axis axis, float x, float z) {
            float fromCenterX = Math.abs(x - centerX);
            float fromCenterZ = Math.abs(z - centerZ);
            return axis == Direction.Axis.X ? fromCenterZ > fromCenterX + EPSILON
                    : fromCenterX > fromCenterZ + EPSILON;
        }

        /**
         * Splits a wall at the ring diagonals, the center of the group and the neighboring tread boundary.
         */
        float[] boundaries(Direction.Axis axis, float normal, float min, float max, CutEdges edges) {
            float normalCenter = axis == Direction.Axis.X ? centerX : centerZ;
            float tangentCenter = axis == Direction.Axis.X ? centerZ : centerX;
            float distance = Math.abs(normal - normalCenter);
            float[] positions = {min, max, 0.5F, tangentCenter - distance, tangentCenter + distance,
                    tangentCenter - CENTER_HALF_WIDTH, tangentCenter + CENTER_HALF_WIDTH,
                    edges.startLimit(), edges.endLimit()};
            Arrays.sort(positions);
            float[] result = new float[positions.length];
            int count = 0;
            for (float position : positions) {
                if (position >= min && position <= max && (count == 0 || position - result[count - 1] > EPSILON)) {
                    result[count++] = position;
                }
            }
            return Arrays.copyOf(result, count);
        }

        boolean inCenter(float x, float z) {
            return Math.abs(x - centerX) <= CENTER_HALF_WIDTH + EPSILON
                    && Math.abs(z - centerZ) <= CENTER_HALF_WIDTH + EPSILON;
        }
    }

    private boolean replaceVerticalFace(MutableQuadView quad, BlockAndTintGetter level, BlockPos pos,
                                        @Nullable Square square, FragmentBuffer fragments) {
        Direction face = quad.lightFace();
        Direction.Axis axis = face.getAxis();
        if (square == null || quad.atlas() != QuadAtlas.BLOCK || !axis.isHorizontal()) {
            return true;
        }

        float y = (quad.y(0) + quad.y(2)) * 0.5F;
        if (y < 0.5F - EPSILON) {
            return true;
        }

        TextureAtlasSprite original = sprites.find(quad);
        boolean cutFace = original == cut.sprite();
        if (!cutFace && !original.contents().name().equals(side)) {
            return true;
        }

        boolean alongZ = axis == Direction.Axis.X;
        float normal = alongZ ? quad.x(0) : quad.z(0);
        float first = alongZ ? quad.z(0) : quad.x(0);
        float third = alongZ ? quad.z(2) : quad.x(2);
        float min = Math.min(first, third);
        float max = Math.max(first, third);
        if (max - min <= EPSILON) {
            return true;
        }

        SurfaceHeight surface = (sampleX, sampleZ) -> woodSurfaceHeight(level, pos, sampleX, sampleZ);
        CutEdges edges = joinedCutEdges(quad, original, face, normal, min, max, surface);
        float[] boundaries = square.boundaries(axis, normal, min, max, edges);
        Material.Baked previous = null;
        float start = min;
        boolean split = false;
        for (int i = 0; i + 1 < boundaries.length; i++) {
            float left = boundaries[i];
            float right = boundaries[i + 1];
            if (right - left <= EPSILON) {
                continue;
            }
            float tangent = (left + right) * 0.5F;
            float x = alongZ ? normal : tangent;
            float z = alongZ ? tangent : normal;
            boolean exposed = cutFace || bordersLowTread(level, pos, face, x, z);
            Material.Baked material = exposed ? exposedMaterial(square, face, x, z, surface) : null;
            if (material == cut && edges.contains(tangent)) {
                material = strippedCut;
            }
            if (i > 0 && material != previous) {
                fragments.add(quad, original, previous, alongZ, min, start, left);
                start = left;
                split = true;
            }
            previous = material;
        }

        if (split) {
            fragments.add(quad, original, previous, alongZ, min, start, max);
            return false;
        }
        if (previous != null && original != previous.sprite()) {
            replaceSprite(quad, original, previous);
        }
        return true;
    }

    /** Keeps the bark pixel at an outside edge and uses stripped cut grain where the same wall continues. */
    private CutEdges joinedCutEdges(MutableQuadView quad, TextureAtlasSprite sprite, Direction face,
                                   float normal, float min, float max, SurfaceHeight surface) {
        if (cut.sprite() == strippedCut.sprite()) {
            return new CutEdges(min, max);
        }
        boolean alongZ = face.getAxis() == Direction.Axis.X;
        float firstU = (quad.u(0) - sprite.getU0()) / (sprite.getU1() - sprite.getU0());
        float thirdU = (quad.u(2) - sprite.getU0()) / (sprite.getU1() - sprite.getU0());
        boolean firstAtMin = Math.abs((alongZ ? quad.z(0) : quad.x(0)) - min) <= EPSILON;
        float minU = firstAtMin ? firstU : thirdU;
        float maxU = firstAtMin ? thirdU : firstU;
        float left = barkLimit(min, max, minU, maxU);
        float right = barkLimit(max, min, maxU, minU);
        return new CutEdges(left > min && continuesWall(face, normal, min - SEAM_PROBE, surface) ? left : min,
                right < max && continuesWall(face, normal, max + SEAM_PROBE, surface) ? right : max);
    }

    private static float barkLimit(float edge, float opposite, float edgeU, float oppositeU) {
        if (Math.abs(oppositeU - edgeU) <= EPSILON || (edgeU >= BARK_BORDER_U && edgeU <= 1F - BARK_BORDER_U)) {
            return edge;
        }
        float limit = edgeU < BARK_BORDER_U ? BARK_BORDER_U : 1F - BARK_BORDER_U;
        float fraction = (limit - edgeU) / (oppositeU - edgeU);
        return edge + (opposite - edge) * Math.clamp(fraction, 0F, 1F);
    }

    private static boolean continuesWall(Direction face, float normal, float tangent, SurfaceHeight surface) {
        float outward = face.getAxisDirection().getStep() * SEAM_PROBE;
        boolean alongZ = face.getAxis() == Direction.Axis.X;
        return alongZ ? surface.at(normal - outward, tangent) == 1D && surface.at(normal + outward, tangent) == 0.5D
                : surface.at(tangent, normal - outward) == 1D && surface.at(tangent, normal + outward) == 0.5D;
    }

    private record CutEdges(float startLimit, float endLimit) {
        boolean contains(float tangent) {
            return tangent < startLimit || tangent > endLimit;
        }
    }

    private Material.Baked exposedMaterial(Square square, Direction face, float x, float z, SurfaceHeight surface) {
        if (!square.ringsCross(face.getAxis(), x, z)) {
            return strippedSide;
        }
        return square.inCenter(x, z) || bordersInsideCorner(face, x, z, surface) ? strippedCut : cut;
    }

    /** Checks whether the face segment meets a half-block vertex backed by three raised quadrants. */
    private static boolean bordersInsideCorner(Direction face, float x, float z, SurfaceHeight surface) {
        boolean alongZ = face.getAxis() == Direction.Axis.X;
        float tangent = alongZ ? z : x;
        float start = (float) Math.floor(tangent * 2F) * 0.5F;
        float normal = alongZ ? x : z;
        float outward = face.getAxisDirection().getStep() * QUARTER_CENTER;
        SurfaceHeight atWall = alongZ ? surface : (n, t) -> surface.at(t, n);
        return insideCorner(atWall, normal, outward, start, QUARTER_CENTER)
                || insideCorner(atWall, normal, outward, start + 0.5F, -QUARTER_CENTER);
    }

    private static boolean insideCorner(SurfaceHeight surface, float normal, float outward, float tangent, float toward) {
        return surface.at(normal + outward, tangent + toward) == 0.5D
                && surface.at(normal - outward, tangent + toward) == 1D
                && surface.at(normal - outward, tangent - toward) == 1D
                && surface.at(normal + outward, tangent - toward) == 1D;
    }

    @FunctionalInterface
    private interface SurfaceHeight {
        double at(float x, float z);
    }

    private double woodSurfaceHeight(BlockAndTintGetter level, BlockPos pos, float x, float z) {
        int blockX = (int) Math.floor(x);
        int blockZ = (int) Math.floor(z);
        BlockPos at = pos.offset(blockX, 0, blockZ);
        BlockState state = level.getBlockState(at);
        return connects(state) ? state.getShape(level, at).max(Direction.Axis.Y, z - blockZ, x - blockX) : 0D;
    }

    /** Buffers the replacement fragments until the original quad emitter finishes applying transforms. */
    private static final class FragmentBuffer {
        private @Nullable MutableMesh mesh;

        void add(MutableQuadView original, TextureAtlasSprite sprite, Material.@Nullable Baked material,
                 boolean alongZ, float min, float start, float end) {
            if (mesh == null) {
                mesh = Renderer.get().mutableMesh();
            }
            QuadEmitter fragment = mesh.emitter().copyFrom(original);
            cropFragment(original, fragment, alongZ, min, start, end);
            if (material != null && sprite != material.sprite()) {
                replaceSprite(fragment, sprite, material);
            }
            fragment.emit();
        }

        void emitTo(QuadEmitter emitter) {
            if (mesh != null) {
                mesh.outputTo(emitter);
            }
        }
    }

    /** Crops a vertical rectangle along its horizontal tangent and interpolates its original UVs. */
    private static void cropFragment(MutableQuadView original, MutableQuadView fragment, boolean alongZ,
                                     float min, float start, float end) {
        for (int vertex = 0; vertex < 4; vertex++) {
            float tangent = alongZ ? original.z(vertex) : original.x(vertex);
            float target = Math.abs(tangent - min) <= EPSILON ? start : end;
            for (int other = 0; other < 4; other++) {
                float across = alongZ ? original.z(other) : original.x(other);
                if (Math.abs(original.y(vertex) - original.y(other)) > EPSILON || Math.abs(across - tangent) <= EPSILON) {
                    continue;
                }
                float fraction = (target - tangent) / (across - tangent);
                float u = original.u(vertex) + (original.u(other) - original.u(vertex)) * fraction;
                float v = original.v(vertex) + (original.v(other) - original.v(vertex)) * fraction;
                fragment.uv(vertex, u, v);
                break;
            }
            fragment.pos(vertex, alongZ ? original.x(vertex) : target, original.y(vertex),
                    alongZ ? target : original.z(vertex));
        }
    }

    /** Only an outside wall with a matching half-height tread against it is exposed cut wood. */
    private boolean bordersLowTread(BlockAndTintGetter level, BlockPos pos, Direction face, float x, float z) {
        float coordinate = face.getAxis() == Direction.Axis.X ? x : z;
        float boundary = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1F : 0F;
        if (Math.abs(coordinate - boundary) > EPSILON) {
            return false;
        }
        BlockPos neighborPos = pos.relative(face);
        BlockState neighbor = level.getBlockState(neighborPos);
        if (!neighbor.is(stair) && !neighbor.is(slab)) {
            return false;
        }

        var shape = neighbor.getShape(level, neighborPos);
        double nearX = x - face.getStepX() * (1D - EPSILON);
        double nearZ = z - face.getStepZ() * (1D - EPSILON);
        return shape.max(Direction.Axis.Y, nearZ, nearX) == 0.5D;
    }

    private static void replaceSprite(MutableQuadView quad, TextureAtlasSprite original, Material.Baked material) {
        TextureAtlasSprite replacement = material.sprite();
        for (int i = 0; i < 4; i++) {
            float u = (quad.u(i) - original.getU0()) / (original.getU1() - original.getU0());
            float v = (quad.v(i) - original.getV0()) / (original.getV1() - original.getV0());
            quad.uv(i, replacement.getU(u), replacement.getV(v));
        }
        quad.postMaterialBake(material);
    }
}
