package br.codex.parasiteassistant;

import br.codex.parasiteassistant.entity.ModItems;
import br.codex.parasiteassistant.entity.ParasitePlayerEntity;
import br.codex.parasiteassistant.fluid.ModFluids;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Missão do netherite: o assistente (com humor acima de 69) dá obsidiana/isqueiro/bússola quando você consegue armadura de ferro,
 * 7 moldes de netherite ao conseguir um lingote, e guia: 2 blocos -> fornalha -> balde -> jogar nele.
 */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID)
public class QuestEvents {
    private static final String[] PENDING = {"QuestIronPending", "QuestIngotPending", "QuestBlocksPending", "QuestMoltenPending"};
    private static final String[] DONE = {"QuestIronDone", "QuestIngotDone", "QuestBlocksDone", "QuestMoltenDone"};
    private static final String BLOCKS_CRAFTED = "QuestBlocksCrafted";

    private static void request(ServerPlayer player, int step) {
        CompoundTag data = AssistantData.of(player);
        if (!data.getBoolean(DONE[step])) data.putBoolean(PENDING[step], true);
    }

    private static void acquired(ServerPlayer player, ItemStack stack) {
        if (stack.getItem() instanceof ArmorItem armor && armor.getMaterial() == ArmorMaterials.IRON) request(player, 0);
        else if (stack.is(Items.NETHERITE_INGOT)) request(player, 1);
    }

    @SubscribeEvent public static void crafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack out = event.getCrafting();
        acquired(player, out);
        if (out.is(Items.NETHERITE_BLOCK)) {
            CompoundTag data = AssistantData.of(player);
            int total = data.getInt(BLOCKS_CRAFTED) + out.getCount();
            data.putInt(BLOCKS_CRAFTED, total);
            if (total >= 2) request(player, 2);
        }
    }

    @SubscribeEvent public static void pickedUp(PlayerEvent.ItemPickupEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) acquired(player, event.getStack());
    }

    @SubscribeEvent public static void smelted(PlayerEvent.ItemSmeltedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSmelting().is(ModFluids.MOLTEN_ITEM.get())) request(player, 3);
    }

    /** Entrega o passo pendente quando o assistente está por perto e com humor acima de 69. */
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 40 != 17) return;
        CompoundTag data = AssistantData.of(player);
        scanInventory(player);
        for (int step = 0; step < PENDING.length; step++) {
            if (data.getBoolean(PENDING[step])) { process(player, data, step); return; }
        }
    }

    /** Também detecta itens que vieram de baú, loot etc. (que não disparam os eventos de craft/pegar). */
    private static void scanInventory(ServerPlayer player) {
        int blocks = 0;
        boolean iron = false, ingot = false, molten = false;
        java.util.List<ItemStack> all = new java.util.ArrayList<>();
        all.addAll(player.getInventory().items);
        all.addAll(player.getInventory().armor);
        all.addAll(player.getInventory().offhand);
        for (ItemStack st : all) {
            if (st.isEmpty()) continue;
            if (st.getItem() instanceof ArmorItem armor && armor.getMaterial() == ArmorMaterials.IRON) iron = true;
            if (st.is(Items.NETHERITE_INGOT)) ingot = true;
            if (st.is(Items.NETHERITE_BLOCK)) blocks += st.getCount();
            if (st.is(ModFluids.MOLTEN_ITEM.get()) || st.is(ModFluids.MOLTEN_BUCKET.get())) molten = true;
        }
        if (iron) request(player, 0);
        if (ingot) request(player, 1);
        if (blocks >= 2) request(player, 2);
        if (molten) request(player, 3);
    }

    private static void process(ServerPlayer player, CompoundTag data, int step) {
        ParasitePlayerEntity assistant = AssistantData.find(player);
        if (assistant == null) return;
        if (assistant.getMood() <= 69) {
            if (player.tickCount % 400 == 17) player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "O assistente quer te ajudar, mas só com o humor acima de 69 (agora: " + assistant.getMood() + ")."), true);
            return;
        }
        // ele se teletransporta até o jogador (mesmo de outra dimensão) para entregar
        if (assistant.level() != player.serverLevel()) {
            net.minecraft.world.entity.Entity moved = assistant.changeDimension(player.serverLevel());
            if (!(moved instanceof ParasitePlayerEntity m)) return;
            assistant = m;
        }
        if (assistant.distanceTo(player) > 4.0F) {
            assistant.getNavigation().stop();
            assistant.setTarget(null);
            assistant.teleportTo(player.getX() + 1.0D, player.getY(), player.getZ() + 1.0D);
            assistant.fallDistance = 0.0F;
        }
        switch (step) {
            case 0 -> {
                assistant.spawnAtLocation(new ItemStack(Items.OBSIDIAN, 15));
                assistant.spawnAtLocation(new ItemStack(Items.FLINT_AND_STEEL));
                assistant.spawnAtLocation(new ItemStack(ModItems.NETHER_COMPASS.get()));
                assistant.spawnAtLocation(new ItemStack(Items.DIAMOND_PICKAXE));
                assistant.sayToOwner("Você já tem ferro! Toma 15 obsidianas e um isqueiro para o portal do Nether, e uma bússola do Nether para achar detritos ancestrais. E uma picareta de diamante de brinde!");
            }
            case 1 -> {
                assistant.spawnAtLocation(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 7));
                assistant.sayToOwner("Uma barra de netherite! Toma 7 moldes de melhoria de netherite. Agora faça dois blocos de netherite.");
            }
            case 2 -> assistant.sayToOwner("Dois blocos de netherite! Agora coloque eles para esquentar na fornalha.");
            case 3 -> assistant.sayToOwner("Virou líquido! Pegue ele com um balde e coloque em mim: clique em mim com o balde.");
            default -> { }
        }
        data.putBoolean(PENDING[step], false);
        data.putBoolean(DONE[step], true);
    }
}
