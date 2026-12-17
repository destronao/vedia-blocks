package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.DripstoneSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * Moves drip particles to the exposed tip of an offset stalactite.
 */
@Mixin(PointedDripstoneBlock.class)
abstract class DripstoneParticleMixin {
    @ModifyArgs(method = "spawnDripParticle(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/Fluid;Lnet/minecraft/core/BlockPos;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private static void vediaBlocks$dripFromAlignedTip(Args args, Level level, BlockPos stalactiteTipPos, BlockState stalactiteTipState,
                                                       Fluid fluidAbove, BlockPos posAbove) {
        Vec3 offset = DripstoneSupport.offset(level, stalactiteTipPos, stalactiteTipState);
        if (offset != Vec3.ZERO) {
            args.set(1, args.<Double>get(1) + offset.x);
            args.set(2, args.<Double>get(2) + offset.y);
            args.set(3, args.<Double>get(3) + offset.z);
        }
    }
}
