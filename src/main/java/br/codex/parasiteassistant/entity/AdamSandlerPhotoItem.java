package br.codex.parasiteassistant.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class AdamSandlerPhotoItem extends Item {
    public AdamSandlerPhotoItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof ParasitePlayerEntity assistant) || !assistant.isOwnedBy(player)) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide) {
            assistant.changeMood(35);
            assistant.setTarget(null);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            player.displayClientMessage(Component.literal("O ParasitePlayer se acalmou com a foto. Humor: " + assistant.getMood()), true);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }
}
