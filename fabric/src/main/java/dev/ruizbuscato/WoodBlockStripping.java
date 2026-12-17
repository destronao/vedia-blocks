package dev.ruizbuscato;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Registers axe stripping for wood shapes on Fabric.
 * The stripped variant retains the block state, including connections and waterlogging where applicable.
 */
final class WoodBlockStripping {
    static void register() {
        Map<Block, Block> strippedByBlock = new HashMap<>();
        for (WoodVariant wood : WoodVariant.ALL) {
            WoodVariant stripped = wood.strippedVariant();
            if (stripped != null) {
                strippedByBlock.put(VediaBlocks.stairsFor(wood), VediaBlocks.stairsFor(stripped));
                strippedByBlock.put(VediaBlocks.slabFor(wood), VediaBlocks.slabFor(stripped));
                if (wood.hasFence()) {
                    strippedByBlock.put(VediaBlocks.fenceFor(wood), VediaBlocks.fenceFor(stripped));
                    strippedByBlock.put(VediaBlocks.fenceGateFor(wood), VediaBlocks.fenceGateFor(stripped));
                    strippedByBlock.put(VediaBlocks.wallFor(wood), VediaBlocks.wallFor(stripped));
                }
            }
        }

        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            ItemStack axe = player.getItemInHand(hand);
            if (player.isSpectator() || !axe.is(ItemTags.AXES)) {
                return InteractionResult.PASS;
            }

            BlockPos pos = hit.getBlockPos();
            BlockState original = level.getBlockState(pos);
            Block stripped = strippedByBlock.get(original.getBlock());
            if (stripped == null) {
                return InteractionResult.PASS;
            }

            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }

            if (!level.mayInteract(player, pos)
                    || !player.mayUseItemAt(pos, hit.getDirection(), axe)) {
                return InteractionResult.FAIL;
            }

            BlockState peeled = stripped.withPropertiesOf(original);
            if (!level.setBlock(pos, peeled, Block.UPDATE_ALL)) {
                return InteractionResult.FAIL;
            }

            level.playSound(null, pos, SoundEvents.AXE_STRIP.value(),
                    SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            axe.hurtAndBreak(1, player, hand);
            return InteractionResult.SUCCESS_SERVER;
        });
    }
}