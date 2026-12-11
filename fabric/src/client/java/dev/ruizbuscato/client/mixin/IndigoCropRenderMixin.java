package dev.ruizbuscato.client.mixin;

import dev.ruizbuscato.terrain.SteppedCropModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "net.fabricmc.fabric.impl.client.indigo.renderer.render.AltModelBlockRendererImpl", remap = false)
abstract class IndigoCropRenderMixin {
    @ModifyVariable(method = "tesselateBlock", at = @At("HEAD"), argsOnly = true)
    private BlockStateModel vediaBlocks$alignCropWithFarmland(BlockStateModel original, QuadEmitter output, float x, float y, float z,
                                                    BlockAndTintGetter level, BlockPos pos, BlockState state,
                                                    BlockStateModel model, long seed) {
        return SteppedCropModel.wrap(original, level, pos, state);
    }
}
