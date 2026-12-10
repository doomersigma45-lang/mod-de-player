package br.codex.parasiteassistant.entity;

import br.codex.parasiteassistant.block.TvBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Controle da TV: clique numa TV para ligar/desligar; clicando no ar usa a TV mais próxima (até 16 blocos). */
public class TvRemoteItem extends Item {
    public TvRemoteItem(Properties properties) { super(properties); }

    private static void toggle(Level level, BlockPos pos, BlockState state, Player player) {
        boolean on = !state.getValue(TvBlock.ON);
        level.setBlock(pos, state.setValue(TvBlock.ON, on), 3);
        player.displayClientMessage(Component.translatable(on ? "message.parasiteassistant.tv_on" : "message.parasiteassistant.tv_off"), true);
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockState state = level.getBlockState(context.getClickedPos());
        if (!(state.getBlock() instanceof TvBlock)) return InteractionResult.PASS;
        if (!level.isClientSide && context.getPlayer() != null) toggle(level, context.getClickedPos(), state, context.getPlayer());
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        BlockPos best = null;
        double bestDist = 16 * 16 + 1;
        BlockPos origin = player.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-16, -8, -16), origin.offset(16, 8, 16))) {
            if (level.getBlockState(p).getBlock() instanceof TvBlock) {
                double d = p.distSqr(origin);
                if (d < bestDist) { bestDist = d; best = p.immutable(); }
            }
        }
        if (best == null) {
            player.displayClientMessage(Component.translatable("message.parasiteassistant.tv_none"), true);
            return InteractionResultHolder.fail(stack);
        }
        toggle(level, best, level.getBlockState(best), player);
        return InteractionResultHolder.success(stack);
    }
}
