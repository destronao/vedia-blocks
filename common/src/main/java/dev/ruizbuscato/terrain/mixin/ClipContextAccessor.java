package dev.ruizbuscato.terrain.mixin;

import net.minecraft.world.level.ClipContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes the block collision mode of a raycast so plant selection can be distinguished from other checks.
 */
@Mixin(ClipContext.class)
public interface ClipContextAccessor {
    @Accessor("block")
    ClipContext.Block vediaBlocks$getBlockMode();
}
