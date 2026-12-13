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
            "NETHER COMPASS (1/3)\nHow to get it: when you obtain a piece of iron armor, the assistant gives you 15 obsidian, a flint and steel and the Nether Compass.\nHe only does this if his mood is above 69 and he is within 32 blocks of you. If nothing happens, the action bar tells you why.",
            "NETHER COMPASS (2/3)\nHold it: the action bar shows the distance to the nearest ancient debris (searches 3 chunks around you).\nEvery ancient debris nearby gets a pulsing orange outline, visible through walls (up to 80 blocks highlighted).",
            "NETHER COMPASS (3/3) - NETHERITE QUEST\n1. Get a netherite ingot: he gives 7 upgrade templates and asks for 2 netherite blocks.\n2. Craft 2 blocks: he tells you to smelt them in a furnace.\n3. A smelted block becomes Molten Netherite; scoop it with a bucket.\n4. Right-click him with the bucket: he becomes Netherite (1100 HP, no tiredness, rarely loses mood).",
            "STALKER (1/4)\nWhen the assistant reaches mood -100 he becomes a Stalker for that world (670 HP, 80 damage, very fast). 25% of the time it is the Spider Stalker: climbs walls and shoots webs.\nIt watches you from afar and attacks when you come within 18 blocks.",
            "STALKER (2/4)\nIt breaks blocks by brute force and builds stairs, pillars and bridges to reach you. It can grab you for 6 hits that ignore armor. It is immune to projectiles and poison.\nIt also spawns on its own to stalk or attack you. Pillagers stop spawning and villages are abandoned.",
            "STALKER (3/4) - KNOCKED DOWN\nWhen a player kills a Stalker it does not die: it falls to the ground, helpless. Right-click it and choose:\n1. Finish: it dies for real. Natural spawns stop.\n2. Forgive: it turns back into your assistant with mood 0. Natural spawns stop too.",
            "STALKER (4/4) - APOLOGY\nAfter being forgiven, the assistant asks you to apologize. If you close the screen, right-click him to see it again:\n1. Apologize: everything stays as it is (mood 0).\n2. No: his mood drops to -10.\nIf a Stalker kills you, it disappears."
    };

    private static final String[] PT = {
            "PARASITE ASSISTANT\nManual\n\nSeu assistente (parasite_player) aparece quando você entra no mundo. Mantenha o humor dele alto!",
            "TECLA K\nChama o assistente: ele se teletransporta para perto de você, mesmo de outra dimensão. Ele não vem enquanto estiver em modo terror.",
            "BOTÃO DIREITO NO ASSISTENTE\nAbre o menu: item aleatório, coletar, construir casa, inventário, descansar, sentar e conversar (faça perguntas).",
            "HUMOR\nMachucá-lo: -4.\nAdam Sandler Photo (botão direito nele): +35.\nAbaixo de -30 ele se vira contra você (modo terror). Em -100 vira um Stalker.",
            "TV + CONTROLE\nUma TV ligada dá +3 de humor a cada 2 minutos ao assistente a até 24 blocos. Clique numa TV com o controle para ligar/desligar; use o controle no ar para alternar a TV mais próxima (16 blocos).",
            "BÚSSOLA DO NETHER (1/3)\nComo conseguir: quando você obtiver uma peça de armadura de ferro, o assistente te dá 15 obsidianas, um isqueiro e a Bússola do Nether.\nEle só faz isso com humor acima de 69 e a até 32 blocos de você. Se nada acontecer, a barra de ação diz o motivo.",
            "BÚSSOLA DO NETHER (2/3)\nSegure-a: a barra de ação mostra a distância até o detrito ancestral mais próximo (busca em 3 chunks ao redor).\nTodo detrito ancestral próximo ganha um contorno laranja pulsante, visível através das paredes (até 80 blocos destacados).",
            "BÚSSOLA DO NETHER (3/3) - MISSÃO NETHERITE\n1. Consiga um lingote de netherite: ele dá 7 moldes de melhoria e pede 2 blocos de netherite.\n2. Faça os 2 blocos: ele manda colocar na fornalha.\n3. O bloco derretido vira Netherite Líquido; pegue com um balde.\n4. Clique nele com o balde: ele vira Netherite (1100 de vida, sem cansaço, raramente perde humor).",
            "STALKER (1/4)\nQuando o humor do assistente chega a -100 ele vira um Stalker naquele mundo (670 de vida, 80 de dano, muito rápido). Em 25% das vezes é o Spider Stalker: escala paredes e solta teias.\nEle observa de longe e ataca se você chegar a 18 blocos.",
            "STALKER (2/4)\nEle quebra blocos na força bruta e constrói escadas, colunas e pontes para te alcançar. Pode te agarrar com 6 golpes que ignoram armadura. É imune a projéteis e veneno.\nEle também surge sozinho para te observar ou atacar. Pillagers param de surgir e as vilas ficam abandonadas.",
            "STALKER (3/4) - CAÍDO\nQuando um jogador mata um Stalker ele não morre: cai no chão, indefeso. Clique nele com o botão direito e escolha:\n1. Finalizar: ele morre de verdade. Os surgimentos naturais param.\n2. Perdoar: ele volta a ser seu assistente com humor 0. Os surgimentos naturais também param.",
            "STALKER (4/4) - DESCULPAS\nDepois de perdoado, o assistente pede que você se desculpe. Se fechar a tela, clique nele para ver de novo:\n1. Desculpar: tudo continua igual (humor 0).\n2. Não: o humor dele cai para -10.\nSe um Stalker te matar, ele desaparece."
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
