package dev.ruizbuscato;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Moves crying obsidian droplets to the exposed surface of a slab or stair.
 */
final class CryingObsidianParticles {
    private static final double SURFACE_GAP = 0.1;

    private CryingObsidianParticles() {}

    /**
     * Traces inward from outside the cell to find an exposed face where a droplet can spawn.
     */
    static void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) != 0) {
            return;
        }

        Direction direction = Direction.getRandom(random);
        if (direction == Direction.UP) {
            return;
        }

        Vec3 sample = Vec3.atLowerCornerOf(pos).add(
                direction.getStepX() == 0 ? random.nextDouble() : 0.5,
                direction.getStepY() == 0 ? random.nextDouble() : 0.5,
                direction.getStepZ() == 0 ? random.nextDouble() : 0.5);
        Vec3 normal = new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
        Vec3 ray = normal.scale(0.5 + SURFACE_GAP);
        var face = state.getShape(level, pos).clip(sample.add(ray), sample.subtract(ray), pos);
        if (face == null) {
            return;
        }

        Vec3 surface = face.getLocation();
        Vec3 outlet = surface.add(normal.scale(SURFACE_GAP));
        BlockPos neighbor = BlockPos.containing(outlet);
        if (!neighbor.equals(pos) && level.getBlockState(neighbor).getCollisionShape(level, neighbor)
                .clip(surface, outlet, neighbor) != null) {
            return;
        }

        level.addParticle(ParticleTypes.DRIPPING_OBSIDIAN_TEAR, outlet.x, outlet.y, outlet.z, 0, 0, 0);
    }
}
