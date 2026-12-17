package dev.ruizbuscato.terrain;

import dev.ruizbuscato.TerrainShapes;
import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapts the quads of a plant model to the support beneath it.
 * <p>The model can be clipped by quadrant so that each part follows the height of its stair tread.
 *
 * @param original vanilla model supplying the geometry and materials
 * @param shiftedQuarters bit mask of quadrants that receive the step offset
 * @param stepOffset vertical shift for the selected quadrants
 * @param offset translation applied to every quad
 */
public record SteppedCropModel(BlockStateModel original, int shiftedQuarters, float stepOffset, Vec3 offset) implements BlockStateModel {
    private static final float DIVIDER = 0.5F;


    /**
     * Returns a wrapped model when the plant or ground cover must move to match its support.
     */
    public static BlockStateModel wrap(BlockStateModel model, BlockAndTintGetter level, BlockPos pos, BlockState state) {
        int raisedRoots = TerrainVegetation.raisedRootQuarters(level, pos, state);
        if (raisedRoots != 0) {
            return new SteppedCropModel(model, raisedRoots, 0.5F, Vec3.ZERO);
        }
        int lowQuarters = TerrainVegetation.lowPlantQuarters(level, pos, state);
        Vec3 offset = TerrainVegetation.plantOffset(level, pos, state);
        return lowQuarters != 0 || offset != Vec3.ZERO ? new SteppedCropModel(model, lowQuarters, -0.5F, offset) : model;
    }

    /**
     * Collects the original parts and wraps the newly added ones. This also implements the model interface used by Fabric.
     */
    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
        int first = parts.size();
        original.collectParts(random, parts);
        for (int i = first; i < parts.size(); i++) {
            parts.set(i, new Part(parts.get(i), shiftedQuarters, stepOffset, offset));
        }
    }

    @Override
    public Material.Baked particleMaterial() {
        return original.particleMaterial();
    }

    @Override
    public int materialFlags() {
        return original.materialFlags();
    }

    /**
     * Retains the original material and adjusts the quad geometry when queried.
     */
    private record Part(BlockStateModelPart original, int shiftedQuarters, float stepOffset, Vec3 offset) implements BlockStateModelPart {
        @Override
        public List<BakedQuad> getQuads(Direction face) {
            List<BakedQuad> quads = original.getQuads(face);
            if (quads.isEmpty()) {
                return quads;
            }

            List<BakedQuad> result = new ArrayList<>();
            for (BakedQuad quad : quads) {
                BakedQuad positioned = offset == Vec3.ZERO ? quad : translate(quad, offset);
                if (shiftedQuarters == 0) {
                    result.add(positioned);
                } else {
                    addSteppedQuad(result, positioned, shiftedQuarters, stepOffset);
                }
            }
            return result;
        }

        @Override
        public boolean useAmbientOcclusion() {
            return original.useAmbientOcclusion();
        }

        @Override
        public Material.Baked particleMaterial() {
            return original.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return original.materialFlags();
        }
    }

    private static BakedQuad translate(BakedQuad quad, Vec3 offset) {
        return new BakedQuad(move(quad.position0(), offset), move(quad.position1(), offset),
                move(quad.position2(), offset), move(quad.position3(), offset),
                quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), quad.direction(), quad.materialInfo());
    }

    private static Vector3fc move(Vector3fc vertex, Vec3 offset) {
        return new Vector3f(vertex).add((float) offset.x, (float) offset.y, (float) offset.z);
    }

    /**
     * Splits the quad on the quadrant boundaries and moves each fragment to the height of its tread.
     */
    private static void addSteppedQuad(List<BakedQuad> result, BakedQuad quad, int shiftedQuarters, float offset) {
        List<Vertex> polygon = List.of(Vertex.from(quad, 0), Vertex.from(quad, 1),
                Vertex.from(quad, 2), Vertex.from(quad, 3));
        if (shiftedQuarters == TerrainShapes.ALL_CROP_QUARTERS) {
            addPolygon(result, quad, polygon, offset);
            return;
        }

        for (int x = 0; x < 2; x++) {
            List<Vertex> column = clip(polygon, Direction.Axis.X, x == 0);
            for (int z = 0; z < 2; z++) {
                List<Vertex> piece = clip(column, Direction.Axis.Z, z == 0);
                float yOffset = (shiftedQuarters & (1 << (x + 2 * z))) != 0 ? offset : 0;
                addPolygon(result, quad, piece, yOffset);
            }
        }
    }

    /**
     * Clips the polygon to the step plane and interpolates texture coordinates at each intersection.
     */
    private static List<Vertex> clip(List<Vertex> polygon, Direction.Axis axis, boolean lower) {
        if (polygon.isEmpty()) {
            return polygon;
        }

        boolean below = false;
        boolean above = false;
        for (Vertex vertex : polygon) {
            float coordinate = vertex.coordinate(axis);
            below |= coordinate < DIVIDER;
            above |= coordinate > DIVIDER;
        }
        if (!below) {
            return lower ? List.of() : polygon;
        }
        if (!above) {
            return lower ? polygon : List.of();
        }

        List<Vertex> result = new ArrayList<>(polygon.size() + 1);
        Vertex previous = polygon.getLast();
        for (Vertex current : polygon) {
            float from = previous.coordinate(axis) - DIVIDER;
            float to = current.coordinate(axis) - DIVIDER;
            if ((from < 0 && to > 0) || (from > 0 && to < 0)) {
                result.add(previous.lerp(current, from / (from - to)));
            }
            if (lower ? to <= 0 : to >= 0) {
                result.add(current);
            }
            previous = current;
        }
        return result;
    }

    /**
     * Emits quads. Triangular fragments repeat their final vertex to match the renderer's input format.
     */
    private static void addPolygon(List<BakedQuad> output, BakedQuad source, List<Vertex> vertices, float yOffset) {
        if (vertices.size() == 4) {
            output.add(bake(source, vertices.get(0), vertices.get(1), vertices.get(2), vertices.get(3), yOffset));
        } else {
            for (int i = 1; i < vertices.size() - 1; i++) {
                Vertex last = vertices.get(i + 1);
                output.add(bake(source, vertices.getFirst(), vertices.get(i), last, last, yOffset));
            }
        }
    }

    private static BakedQuad bake(BakedQuad source, Vertex a, Vertex b, Vertex c, Vertex d, float yOffset) {
        return new BakedQuad(a.position(yOffset), b.position(yOffset), c.position(yOffset), d.position(yOffset),
                a.uv(), b.uv(), c.uv(), d.uv(), source.direction(), source.materialInfo());
    }

    private record Vertex(Vector3fc position, long uv) {
        static Vertex from(BakedQuad quad, int index) {
            return new Vertex(quad.position(index), quad.packedUV(index));
        }

        float coordinate(Direction.Axis axis) {
            return axis == Direction.Axis.X ? position.x() : position.z();
        }

        Vector3fc position(float yOffset) {
            return yOffset == 0 ? position : new Vector3f(position).add(0, yOffset, 0);
        }

        Vertex lerp(Vertex other, float fraction) {
            float u = UVPair.unpackU(uv);
            float v = UVPair.unpackV(uv);
            return new Vertex(new Vector3f(position).lerp(other.position, fraction),
                    UVPair.pack(u + (UVPair.unpackU(other.uv) - u) * fraction,
                            v + (UVPair.unpackV(other.uv) - v) * fraction));
        }
    }
}
