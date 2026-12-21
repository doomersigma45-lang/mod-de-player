package br.codex.parasiteassistant;

import br.codex.parasiteassistant.entity.ParasitePlayerEntity;
import br.codex.parasiteassistant.entity.StalkerEntity;
import br.codex.parasiteassistant.network.CorruptionPacket;
import br.codex.parasiteassistant.network.ModNetwork;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import br.codex.parasiteassistant.entity.CorruptedAttackGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;

/** Corrupção do mundo: cresce com o tempo enquanto o assistente está em modo terror (ou já virou stalker). */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID)
public class CorruptionEvents {
    /** Ticks para a corrupção chegar ao máximo (20 minutos). */
    public static final long MAX = 24000L;
    private static final UUID DAMAGE_ID = UUID.fromString("5b1f0c2e-7d9a-4f55-9a11-0c0a11c0de01");
    private static final UUID HEALTH_ID = UUID.fromString("5b1f0c2e-7d9a-4f55-9a11-0c0a11c0de02");
    private static final UUID SPEED_ID = UUID.fromString("5b1f0c2e-7d9a-4f55-9a11-0c0a11c0de03");
    private static int lastStep = -1;
    public static volatile int currentStep;
    /** true enquanto o terror está ativo (assistente em modo terror ou já virou stalker). */
    public static volatile boolean terror;

    /** Corrupção vale no overworld, no nether e no end (nunca nas dimensões distorcidas). */
    public static boolean affects(Level level) {
        return level.dimension() == Level.OVERWORLD || level.dimension() == Level.NETHER || level.dimension() == Level.END;
    }

    /** Passo enviado ao cliente: no modo terror o visual (névoa, cores invertidas, céu) já começa forte. */
    public static int visual(int step) {
        return terror ? Math.max(step, 10) : step;
    }

    public static int step(StalkerWorld world) {
        return (int) Math.max(0, Math.min(20, world.corruption() * 20L / MAX));
    }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) return;
        StalkerWorld world = StalkerWorld.get(server.overworld());
        boolean active = world.isTransformed();
        terror = active;
        if (active) taunt(server);
        long c = world.corruption();
        long next = active ? Math.min(MAX, c + 20) : Math.max(0, c - 10); // some devagar quando o terror acaba
        if (next != c) world.setCorruption(next);
        int step = step(world);
        currentStep = step;
        int vis = visual(step);
        if (vis != lastStep) {
            lastStep = vis;
            ModNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new CorruptionPacket(vis));
        }
    }

    private static final String[] TAUNTS = {
            "Já está cansado? Eu ainda nem comecei.",
            "Olha a água... lembra como ela era azul?",
            "Corra. Eu gosto quando você corre.",
            "Quanto tempo mais você aguenta?",
            "Eu estou logo atrás de você.",
            "Seu inventário ficou tão bonito, não acha?",
            "Ninguém vem te salvar.",
            "Você devia ter me tratado melhor.",
            "As árvores perderam as folhas. Você vai perder mais que isso.",
            "Pode tentar dormir. Eu não durmo."
    };
    private static final java.util.Map<UUID, Long> NEXT_TAUNT = new java.util.HashMap<>();

    /** No modo terror (stalker no mundo) ele fica provocando o jogador de tempos em tempos. */
    private static void taunt(MinecraftServer server) {
        long now = server.getTickCount();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Long next = NEXT_TAUNT.get(player.getUUID());
            if (next == null) { NEXT_TAUNT.put(player.getUUID(), now + 600 + player.getRandom().nextInt(1200)); continue; }
            if (now < next) continue;
            NEXT_TAUNT.put(player.getUUID(), now + 900 + player.getRandom().nextInt(1500));
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("<parasite_player> " + TAUNTS[player.getRandom().nextInt(TAUNTS.length)])
                    .withStyle(net.minecraft.ChatFormatting.DARK_RED));
        }
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            int step = visual(step(StalkerWorld.get(sp.serverLevel())));
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new CorruptionPacket(step));
        }
    }

    /** Mobs que entram no mundo ficam mais fortes conforme a corrupção. */
    @SubscribeEvent public static void join(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Mob mob)) return;
        corrupt(mob, level);
    }

    /** Mobs já carregados também se corrompem quando o mundo passa do nível mínimo. */
    @SubscribeEvent public static void lateCorruption(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)) return;
        if (mob.tickCount % 40 != 3 || currentStep < 2 || AGGRESSIVE.contains(mob) || !CHECKED.add(mob)) return;
        corrupt(mob, level);
    }

    private static void corrupt(Mob mob, ServerLevel level) {
        if (mob instanceof StalkerEntity || mob instanceof ParasitePlayerEntity || mob instanceof TamableAnimal) return;
        if (!affects(level)) return;
        double l = step(StalkerWorld.get(level)) / 20.0D;
        if (l < 0.1D) return;
        boost(mob, Attributes.ATTACK_DAMAGE, DAMAGE_ID, l * 2.0D);
        boost(mob, Attributes.MOVEMENT_SPEED, SPEED_ID, l * 0.2D);
        boost(mob, Attributes.MAX_HEALTH, HEALTH_ID, l * 0.5D);
        mob.setHealth(mob.getMaxHealth());
        // qualquer mob corrompido só quer atacar o jogador
        if (mob instanceof PathfinderMob pm && AGGRESSIVE.add(pm)) {
            pm.targetSelector.addGoal(0, new NearestAttackableTargetGoal<>(pm, Player.class, 0, false, false, null));
            if (pm.getAttribute(Attributes.ATTACK_DAMAGE) == null) {
                pm.goalSelector.addGoal(1, new CorruptedAttackGoal(pm, (float) (3.0D + 7.0D * l)));
            }
            CorruptedMobs.onCorrupted(pm, level);
        }
    }

    private static final java.util.Set<Mob> CHECKED = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    static final java.util.Set<Mob> AGGRESSIVE = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    private static void boost(Mob mob, Attribute attribute, UUID id, double amount) {
        AttributeInstance inst = mob.getAttribute(attribute);
        if (inst == null || inst.getModifier(id) != null) return;
        inst.addTransientModifier(new AttributeModifier(id, "parasiteassistant_corruption", amount, AttributeModifier.Operation.MULTIPLY_BASE));
    }

    private static boolean exploding;

    /** Explosão de creeper cinco vezes maior (raio 3 -> 15; carregado 6 -> 30). */
    @SubscribeEvent public static void creeperBoom(ExplosionEvent.Start event) {
        if (exploding || !(event.getExplosion().getExploder() instanceof Creeper creeper)) return;
        if (!(event.getLevel() instanceof ServerLevel level) || !affects(level)) return;
        event.setCanceled(true);
        float radius = (creeper.isPowered() ? 6.0F : 3.0F) * 5.0F;
        Level.ExplosionInteraction mode = level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE;
        exploding = true;
        try {
            level.explode(creeper, creeper.getX(), creeper.getY(0.0625D), creeper.getZ(), radius, mode);
        } finally {
            exploding = false;
        }
    }

    private CorruptionEvents() { }
}
