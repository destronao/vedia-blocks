package dev.ruizbuscato.terrain.mixin;

import dev.ruizbuscato.BlockVariant;
import dev.ruizbuscato.TerrainShapes;
import dev.ruizbuscato.TerrainVegetation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.VegetationPatchFeature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.SimpleStateProvider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.Predicate;

/**
 * Lets regular and pale moss spread across terrain shapes on the server.
 * Replacing the material preserves the original geometry.
 */
@Mixin(VegetationPatchFeature.class)
abstract class MossPatchMixin {
    @Shadow @Final protected Holder<BlockStateProvider> groundState;

    @Redirect(method = "placeGroundPatch", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;isFaceSturdy(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z"))
    private boolean vediaBlocks$includeShapedGround(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return state.isFaceSturdy(level, pos, face)
                || face == Direction.UP && vediaBlocks$isMossPatch(level) && TerrainVegetation.baseSoil(state) != state;
    }

    @Redirect(method = "placeGround", at = @At(value = "INVOKE", target = "Ljava/util/function/Predicate;test(Ljava/lang/Object;)Z"))
    private boolean vediaBlocks$testOriginalGround(Predicate<BlockState> predicate, Object ground, WorldGenLevel level,
                                                  Predicate<BlockState> replaceable, RandomSource random, BlockPos.MutableBlockPos belowPos, int depth) {
        BlockState state = (BlockState) ground;
        return predicate.test(vediaBlocks$isMossPatch(level) ? TerrainVegetation.baseSoil(state) : state);
    }

    @Redirect(method = "placeGround", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/WorldGenLevel;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean vediaBlocks$keepGroundShape(WorldGenLevel level, BlockPos pos, BlockState moss, int flags) {
        if (vediaBlocks$isMossPatch(level)) {
            BlockState ground = level.getBlockState(pos);
            if (TerrainVegetation.baseSoil(ground) != ground) {
                BlockVariant material = moss.is(Blocks.PALE_MOSS_BLOCK) ? BlockVariant.PALE_MOSS : BlockVariant.MOSS;
                moss = TerrainShapes.replaceMaterial(ground, material);
            }
        }
        return level.setBlock(pos, moss, flags);
    }

    @Unique
    private boolean vediaBlocks$isMossPatch(BlockGetter level) {
        return level instanceof ServerLevel && groundState.value() instanceof SimpleStateProvider provider
                && (provider.state().is(Blocks.MOSS_BLOCK) || provider.state().is(Blocks.PALE_MOSS_BLOCK));
    }
}
