package br.codex.parasiteassistant;

import br.codex.parasiteassistant.entity.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Kit inicial (uma vez por jogador em cada mundo): manual em inglês, manual em português e a Adam Sandler Photo. */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID)
public class StarterKit {
    private static final String FLAG = "parasiteassistant_starter_kit";

    private static final String[] EN = {
            "PARASITE ASSISTANT\nManual\n\nYour assistant (parasite_player) appears when you enter the world. Keep his mood high!",
            "KEY K\nCalls the assistant: he teleports next to you, even from another dimension. He will not come while he is in terror mode.",
            "RIGHT-CLICK THE ASSISTANT\nOpens the menu: random item, collect, build house, inventory, rest, sit and talk (ask him questions).",
            "MOOD\nHurting him: -4.\nAdam Sandler Photo (right-click him): +35.\nBelow -30 he turns on you (terror mode). At -100 he becomes a Stalker.",
            "TV + REMOTE\nA TV that is on gives +3 mood every 2 minutes to the assistant within 24 blocks. Right-click a TV with the remote to toggle it; use the remote in the air to toggle the nearest TV (16 blocks).",
            "NETHER COMPASS\nHold it to see the distance to ancient debris on the action bar. Nearby debris glows through walls.",
            "STALKER\nIf you knock a Stalker down, right-click it: Finish him, or Forgive him. A forgiven assistant asks for an apology: Apologize, or refuse (his mood becomes -10).\nIn terror mode the world corrupts. Good luck."
    };

    private static final String[] PT = {
            "PARASITE ASSISTANT\nManual\n\nSeu assistente (parasite_player) aparece quando você entra no mundo. Mantenha o humor dele alto!",
            "TECLA K\nChama o assistente: ele se teletransporta para perto de você, mesmo de outra dimensão. Ele não vem enquanto estiver em modo terror.",
            "BOTÃO DIREITO NO ASSISTENTE\nAbre o menu: item aleatório, coletar, construir casa, inventário, descansar, sentar e conversar (faça perguntas).",
            "HUMOR\nMachucá-lo: -4.\nAdam Sandler Photo (botão direito nele): +35.\nAbaixo de -30 ele se vira contra você (modo terror). Em -100 vira um Stalker.",
            "TV + CONTROLE\nUma TV ligada dá +3 de humor a cada 2 minutos ao assistente a até 24 blocos. Clique numa TV com o controle para ligar/desligar; use o controle no ar para alternar a TV mais próxima (16 blocos).",
            "BÚSSOLA DO NETHER\nSegure para ver a distância até detritos ancestrais na barra de ação. Os detritos próximos brilham através das paredes.",
            "STALKER\nSe você derrubar um Stalker, clique nele com o botão direito: Finalizar ou Perdoar. O assistente perdoado pede desculpas: Desculpar, ou recusar (humor -10).\nNo modo terror o mundo se corrompe. Boa sorte."
    };

    private static ItemStack book(String title, String[] pages) {
        ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString("title", title);
        tag.putString("author", "Parasite Assistant");
        ListTag list = new ListTag();
        for (String page : pages) list.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(page))));
        tag.put("pages", list);
        return stack;
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag data = AssistantData.of(player);
        if (data.getBoolean(FLAG)) return;
        data.putBoolean(FLAG, true);
        give(player, book("Parasite Assistant Manual", EN));
        give(player, book("Manual do Parasite Assistant", PT));
        give(player, new ItemStack(ModItems.ADAM_SANDLER_PHOTO.get()));
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    private StarterKit() { }
}
