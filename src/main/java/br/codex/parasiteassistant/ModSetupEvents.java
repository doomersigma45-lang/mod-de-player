package br.codex.parasiteassistant;

import br.codex.parasiteassistant.entity.ModEntities;
import br.codex.parasiteassistant.entity.ParasitePlayerEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import br.codex.parasiteassistant.entity.ModItems;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import java.util.Locale;

@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
class ModSetupEvents {
    @SubscribeEvent static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.ADAM_SANDLER_PHOTO);
            event.accept(br.codex.parasiteassistant.block.ModBlocks.TV_ITEM);
            event.accept(ModItems.TV_REMOTE);
            event.accept(ModItems.NETHER_COMPASS);
            event.accept(br.codex.parasiteassistant.fluid.ModFluids.MOLTEN_ITEM);
            event.accept(br.codex.parasiteassistant.fluid.ModFluids.MOLTEN_BUCKET);
        }
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            br.codex.parasiteassistant.block.ModBlocks.DIM_ITEMS.forEach(item -> event.accept(item.get()));
        }
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ModItems.SUPREME_SWORD);
        }
    }

    @SubscribeEvent static void attributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.PARASITE_PLAYER.get(), ParasitePlayerEntity.createAttributes().build());
        event.put(ModEntities.SPIDER_STALKER.get(), br.codex.parasiteassistant.entity.StalkerEntity.createAttributes().build());
        event.put(ModEntities.STALKER.get(), br.codex.parasiteassistant.entity.StalkerEntity.createAttributes().build());
        event.put(ModEntities.DREAM_MAN.get(), br.codex.parasiteassistant.entity.dream.DreamManEntity.createAttributes().build());
        event.put(ModEntities.EYE.get(), br.codex.parasiteassistant.entity.dream.EyeEntity.createAttributes().build());
        event.put(ModEntities.SLENDERMAN.get(), br.codex.parasiteassistant.entity.dream.SlenderEntity.createAttributes().build());
        event.put(ModEntities.RAKE.get(), br.codex.parasiteassistant.entity.dream.RakeEntity.createAttributes().build());
        event.put(ModEntities.HEROBRINE.get(), br.codex.parasiteassistant.entity.dream.HerobrineEntity.createAttributes().build());
        event.put(ModEntities.UNFORTUNATE_DEVELOPMENT.get(), br.codex.parasiteassistant.entity.dream.UnfortunateEntity.createAttributes().build());
    }
}

@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID)
class GameplayEvents {
    private static final String ASSISTANT_ACTIVE = "parasiteassistant_active";
    private static final String ASSISTANT_MOOD = "parasiteassistant_mood";
    private static final String ASSISTANT_INVENTORY = "parasiteassistant_inventory";
    private static final String ASSISTANT_RESPAWN_AT = "parasiteassistant_respawn_at";

    private static net.minecraft.nbt.CompoundTag data(ServerPlayer player) { return AssistantData.of(player); }

    /** O assistente aparece assim que o jogador entra no mundo (e só nesse momento, não ao renascer). */
    @SubscribeEvent static void playerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) { ensureAssistant(player); AssistantLife.afterLogin(player); }
    }

    /**
     * Quando o jogador renasce, o assistente que já existe é trazido até ele (mesmo de outra dimensão).
     * Só se o antigo não estiver carregado (ficou longe) é criado um novo, com o humor e os itens salvos;
     * o antigo se apaga sozinho quando carregar.
     */
    @SubscribeEvent static void playerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ParasitePlayerEntity assistant = findAssistant(player);
        if (assistant == null) {
            data(player).putBoolean(AssistantData.ACTIVE, false);
            ensureAssistant(player);
            return;
        }
        if (assistant.level() != player.serverLevel()) {
            net.minecraft.world.entity.Entity moved = assistant.changeDimension(player.serverLevel());
            if (!(moved instanceof ParasitePlayerEntity movedAssistant)) return;
            assistant = movedAssistant;
        }
        assistant.moveTo(player.getX() + 1.0D, player.getY(), player.getZ() + 1.0D, assistant.getYRot(), assistant.getXRot());
        assistant.getNavigation().stop();
        assistant.setTarget(assistant.isTerrorMode() ? player : null);
    }

    static ParasitePlayerEntity findAssistant(ServerPlayer player) {
        for (net.minecraft.server.level.ServerLevel level : player.server.getAllLevels()) {
            for (net.minecraft.world.entity.Entity entity : level.getAllEntities()) {
                if (entity instanceof ParasitePlayerEntity a && a.isAlive() && !a.isRemoved()
                        && player.getUUID().equals(a.getOwnerUUID())) return a;
            }
        }
        return null;
    }

    // Só repõe o assistente se ELE morreu (não por causa do jogador renascer).
    @SubscribeEvent static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        net.minecraft.nbt.CompoundTag data = data(player);
        if (!data.getBoolean(ASSISTANT_ACTIVE) && data.contains(ASSISTANT_RESPAWN_AT)
                && data.getLong(ASSISTANT_RESPAWN_AT) > 0L
                && player.serverLevel().getGameTime() >= data.getLong(ASSISTANT_RESPAWN_AT)) {
            ensureAssistant(player);
        }
    }

    static void ensureAssistant(ServerPlayer player) {
        if (StalkerWorld.get(player.serverLevel()).isTransformed()) return; // o assistente virou o stalker
        net.minecraft.nbt.CompoundTag data = data(player);
        if (data.getBoolean(ASSISTANT_ACTIVE)) return;
        ParasitePlayerEntity assistant = ModEntities.PARASITE_PLAYER.get().create(player.serverLevel());
        if (assistant == null) return;
        assistant.tame(player);
        assistant.setOwnerUUID(player.getUUID());
        if (data.getBoolean(AssistantData.NETHERITE)) assistant.setNetherite(true);
        assistant.setMoodFromSave(data.contains(ASSISTANT_MOOD) ? data.getInt(ASSISTANT_MOOD) : 70);
        if (data.contains(ASSISTANT_INVENTORY, 10)) { // devolve o que ele tinha antes de morrer
            assistant.loadInventoryTag(data.getCompound(ASSISTANT_INVENTORY));
            data.remove(ASSISTANT_INVENTORY);
        }
        assistant.setPos(player.getX() + 1.0D, player.getY(), player.getZ() + 1.0D);
        assistant.setPersistenceRequired();
        if (player.serverLevel().addFreshEntity(assistant)) {
            data.putBoolean(ASSISTANT_ACTIVE, true);
            data.putString(AssistantData.UUID_KEY, assistant.getUUID().toString());
            data.putLong(ASSISTANT_RESPAWN_AT, 0L);
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("parasite_player apareceu para acompanhar você."));
        }
    }

    @SubscribeEvent static void assistantDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ParasitePlayerEntity assistant)
                || !(assistant.getOwner() instanceof ServerPlayer owner)) return;
        if (event.getSource().getEntity() instanceof Player) {
            assistant.changeMood(-35);
            owner.sendSystemMessage(net.minecraft.network.chat.Component.literal("parasite_player lembra que você o derrotou. Humor: " + assistant.getMood()));
        }
        net.minecraft.nbt.CompoundTag data = data(owner);
        data.putInt(ASSISTANT_MOOD, assistant.getMood());
        data.putBoolean(ASSISTANT_ACTIVE, false);
        data.put(ASSISTANT_INVENTORY, assistant.saveInventoryTag()); // mantém os itens ao morrer
        assistant.clearInventory();
        data.putLong(ASSISTANT_RESPAWN_AT, owner.serverLevel().getGameTime() + 100L);
    }

    @SubscribeEvent static void chat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        String message = event.getMessage().getString().toLowerCase(Locale.ROOT);
        if (!message.contains("parasite_player") && !message.contains("parasite player") && !message.contains("assistente")) return;
        ParasitePlayerEntity assistant = player.serverLevel().getEntitiesOfClass(ParasitePlayerEntity.class,
                player.getBoundingBox().inflate(256.0D), mob -> mob.isOwnedBy(player)).stream().findFirst().orElse(null);
        if (assistant == null) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Não consigo encontrar seu parasite_player agora."));
            return;
        }
        if (message.contains("casa") || message.contains("constru")) {
            assistant.buildHouseForOwner();
        } else if (message.contains("humor")) {
            assistant.sayToOwner("Meu humor está em " + assistant.getMood() + "/100.");
        } else if (message.contains("seguir") || message.contains("venha")) {
            assistant.setOrderedToSit(false);
            assistant.sayToOwner("Estou seguindo você.");
        } else if (message.contains("espera") || message.contains("parar")) {
            assistant.setOrderedToSit(true);
            assistant.sayToOwner("Vou esperar aqui.");
        } else if (message.contains("oi") || message.contains("olá") || message.contains("ola")) {
            assistant.sayToOwner(assistant.isTerrorMode() ? "Ainda estou irritado..." : "Olá! Estou aqui para ajudar.");
        } else {
            assistant.sayToOwner(assistant.isTerrorMode() ? "Não consigo pensar em outra coisa além da minha raiva." : "Entendi. Vou continuar ajudando você.");
        }
    }

    /** Hostis em geral ignoram o assistente (85% deles, sempre os mesmos); pillagers e variantes não. */
    @SubscribeEvent static void ignoreAssistant(net.minecraftforge.event.entity.living.LivingChangeTargetEvent event) {
        if (!(event.getNewTarget() instanceof ParasitePlayerEntity)) return;
        net.minecraft.world.entity.LivingEntity mob = event.getEntity();
        if (mob instanceof net.minecraft.world.entity.raid.Raider) return;
        if (mob instanceof net.minecraft.world.entity.monster.Enemy && Math.floorMod(mob.getUUID().hashCode(), 100) < 85) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent static void hurt(LivingHurtEvent event) {
        // O parasite_player recebe 15% a menos de dano
        if (event.getEntity() instanceof ParasitePlayerEntity) event.setAmount(event.getAmount() * 0.85F);
        // Dano de um jogador no parasite_player: -4 de humor
        if (event.getEntity() instanceof ParasitePlayerEntity assistant
                && event.getSource().getEntity() instanceof Player
                && !assistant.level().isClientSide) {
            assistant.changeMood(-4);
        }
        if (!(event.getSource().getEntity() instanceof net.minecraft.world.entity.player.Player attacker)) return;
        if (!(event.getEntity() instanceof net.minecraft.world.entity.npc.AbstractVillager)
                && !(event.getEntity() instanceof net.minecraft.world.entity.animal.IronGolem)) return;
        attacker.level().getEntitiesOfClass(ParasitePlayerEntity.class,
                attacker.getBoundingBox().inflate(32.0D), helper -> helper.isOwnedBy(attacker))
                .forEach(helper -> helper.changeMood(-25));
    }
}

