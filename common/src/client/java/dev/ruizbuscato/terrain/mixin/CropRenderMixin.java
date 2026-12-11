package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.terrain.SteppedCropModel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ModelBlockRenderer.class)
abstract class CropRenderMixin {
    @ModifyVariable(method = "tesselateBlock", at = @At("HEAD"), argsOnly = true)
    private BlockStateModel vediaBlocks$alignCropWithFarmland(BlockStateModel original, BlockQuadOutput output, float x, float y, float z,
                                                    BlockAndTintGetter level, BlockPos pos, BlockState state,
                                                    BlockStateModel model, long seed) {
        return SteppedCropModel.wrap(original, level, pos, state);
    }
}
