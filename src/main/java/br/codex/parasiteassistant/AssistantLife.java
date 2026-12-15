package br.codex.parasiteassistant;

import br.codex.parasiteassistant.entity.ParasitePlayerEntity;
import br.codex.parasiteassistant.entity.TameAnimalsGoal;
import com.mojang.authlib.GameProfile;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Vida social do parasite_player: aparece na lista de jogadores (TAB), anuncia que entrou no mundo,
 * perde humor se o jogador mata um animal que ele domesticou e guarda a caça do modo "comida".
 */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID)
public final class AssistantLife {
    private static final Set<UUID> SHOWN = new HashSet<>();

    private AssistantLife() { }

    /** Identidade fixa (por dono) do assistente na lista de jogadores. */
    private static UUID tabId(UUID owner) { return UUID.nameUUIDFromBytes(("parasite_player:" + owner).getBytes(java.nio.charset.StandardCharsets.UTF_8)); }

    private static boolean active(ServerPlayer p) { return AssistantData.of(p).getBoolean(AssistantData.ACTIVE); }

    private static ClientboundPlayerInfoUpdatePacket addPacket(MinecraftServer server, List<ServerPlayer> owners) {
        List<ServerPlayer> fakes = new ArrayList<>();
        for (ServerPlayer o : owners) fakes.add(FakePlayerFactory.get(server.overworld(), new GameProfile(tabId(o.getUUID()), "parasite_player")));
        return new ClientboundPlayerInfoUpdatePacket(EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER,
                ClientboundPlayerInfoUpdatePacket.Action.UPDATE_LISTED, ClientboundPlayerInfoUpdatePacket.Action.UPDATE_LATENCY,
                ClientboundPlayerInfoUpdatePacket.Action.UPDATE_GAME_MODE), fakes);
    }

    /** Mensagem de entrada (como a de um jogador) e a entrada na lista TAB para o jogador que acabou de logar. */
    public static void afterLogin(ServerPlayer p) {
        MinecraftServer server = p.server;
        if (active(p)) {
            server.getPlayerList().broadcastSystemMessage(Component.translatable("multiplayer.player.joined", "parasite_player").withStyle(ChatFormatting.YELLOW), false);
        }
        List<ServerPlayer> owners = new ArrayList<>();
        for (ServerPlayer o : server.getPlayerList().getPlayers()) if (active(o)) owners.add(o);
        SHOWN.clear(); // força reenviar para todos na próxima verificação
        if (!owners.isEmpty()) p.connection.send(addPacket(server, owners));
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        UUID id = tabId(p.getUUID());
        SHOWN.remove(id);
        p.server.getPlayerList().broadcastAll(new ClientboundPlayerInfoRemovePacket(List.of(id)));
    }

    /** Mantém a lista TAB em dia: adiciona quando o assistente existe e remove quando some (ex.: virou stalker). */
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 40 != 13) return;
        MinecraftServer server = event.getServer();
        List<ServerPlayer> add = new ArrayList<>();
        for (ServerPlayer o : server.getPlayerList().getPlayers()) {
            UUID id = tabId(o.getUUID());
            if (active(o)) {
                if (SHOWN.add(id)) add.add(o);
            } else if (SHOWN.remove(id)) {
                server.getPlayerList().broadcastAll(new ClientboundPlayerInfoRemovePacket(List.of(id)));
            }
        }
        if (!add.isEmpty()) server.getPlayerList().broadcastAll(addPacket(server, add));
    }

    /** Matar um animal domesticado pelo assistente: -30 de humor. Matar a caça do modo comida conta como abate. */
    @SubscribeEvent public static void death(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide) return;
        if (event.getSource().getEntity() instanceof ServerPlayer killer && dead.getPersistentData().getBoolean(TameAnimalsGoal.TAMED_BY_ASSISTANT)) {
            ParasitePlayerEntity a = GameplayEvents.findAssistant(killer);
            if (a == null && dead instanceof TamableAnimal t && t.getOwnerUUID() != null && killer.server.getPlayerList().getPlayer(t.getOwnerUUID()) != null) {
                a = GameplayEvents.findAssistant(killer.server.getPlayerList().getPlayer(t.getOwnerUUID()));
            }
            if (a == null && dead instanceof AbstractHorse h && h.getOwnerUUID() != null && killer.server.getPlayerList().getPlayer(h.getOwnerUUID()) != null) {
                a = GameplayEvents.findAssistant(killer.server.getPlayerList().getPlayer(h.getOwnerUUID()));
            }
            if (a != null) {
                a.changeMood(-30);
                a.sayToOwner("Você matou um animal que eu domestiquei! Por quê?!");
            }
        }
        if (event.getSource().getEntity() instanceof ParasitePlayerEntity a && a.isFoodMode()) a.addFoodKill();
    }

    /** O que a caça do assistente solta vai direto para o estoque dele (carne, couro, lã...). */
    @SubscribeEvent public static void drops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof ParasitePlayerEntity a) || !a.isFoodMode() || a.level().isClientSide) return;
        for (ItemEntity drop : event.getDrops()) a.addToStash(drop.getItem().copy());
        event.setCanceled(true);
    }
}
