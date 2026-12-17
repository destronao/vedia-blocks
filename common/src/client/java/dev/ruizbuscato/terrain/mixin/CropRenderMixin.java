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

/**
 * Applies the model that aligns crops and vegetation with their support in the vanilla renderer.
 */
@Mixin(ModelBlockRenderer.class)
abstract class CropRenderMixin {
    @ModifyVariable(method = "tesselateBlock", at = @At("HEAD"), argsOnly = true, name = {"model", "arg7", "arg8"})
    private BlockStateModel vediaBlocks$alignCropWithFarmland(BlockStateModel model, BlockQuadOutput output, float x, float y, float z,
                                                    BlockAndTintGetter level, BlockPos pos, BlockState blockState) {
        return SteppedCropModel.wrap(model, level, pos, blockState);
    }
}
