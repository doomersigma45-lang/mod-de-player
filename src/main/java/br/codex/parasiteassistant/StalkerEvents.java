package br.codex.parasiteassistant;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Illusioner;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import br.codex.parasiteassistant.entity.ModEntities;
import br.codex.parasiteassistant.entity.StalkerEntity;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;

import java.util.List;

/** Eventos do mundo depois que o assistente se transforma. */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID)
public class StalkerEvents {
    /** Pillagers e variantes param de surgir naturalmente (patrulhas, spawn natural e postos). */
    @SubscribeEvent public static void noRaiders(MobSpawnEvent.FinalizeSpawn event) {
        ServerLevel level = event.getLevel().getLevel();
        var mob = event.getEntity();
        boolean raider = mob instanceof Pillager || mob instanceof Vindicator || mob instanceof Evoker
                || mob instanceof Illusioner || mob instanceof Ravager;
        if (!raider) return;
        MobSpawnType type = event.getSpawnType();
        if (type != MobSpawnType.NATURAL && type != MobSpawnType.PATROL && type != MobSpawnType.STRUCTURE) return;
        if (StalkerWorld.get(level).isTransformed()) event.setSpawnCancelled(true);
    }

    /** As vilas ao redor dos jogadores ficam abandonadas: os aldeões viram zumbis aldeões. */
    @SubscribeEvent public static void abandonVillages(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 200 != 31) return;
        ServerLevel level = player.serverLevel();
        if (!StalkerWorld.get(level).isTransformed()) return;
        List<Villager> villagers = level.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(64.0D));
        int converted = 0;
        for (Villager v : villagers) {
            if (converted >= 4) break;
            if (!level.structureManager().getStructureWithPieceAt(v.blockPosition(), StructureTags.VILLAGE).isValid()) continue;
            var zombie = v.convertTo(EntityType.ZOMBIE_VILLAGER, false);
            if (zombie != null) { zombie.setPersistenceRequired(); converted++; }
        }
    }

    /** Quando um stalker mata o jogador, ele some. Quando um stalker morre, param de surgir stalkers naturalmente. */
    @SubscribeEvent public static void stalkerDeaths(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide) return;
        // morto por um jogador: o stalker fica caído no chão (em vez de morrer) e espera a decisão
        if (event.getEntity() instanceof StalkerEntity down && !down.isExecuting() && !down.isDowned()
                && event.getSource().getEntity() instanceof ServerPlayer killerPlayer) {
            event.setCanceled(true);
            down.setHealth(Math.max(10.0F, down.getMaxHealth() * 0.05F));
            down.down();
            killerPlayer.sendSystemMessage(Component.literal("O stalker caiu no chão. Clique nele com o botão direito para decidir o destino dele."));
            return;
        }
        if (event.getEntity() instanceof Player && event.getSource().getEntity() instanceof StalkerEntity killer) {
            killer.discard();
        }
        if (event.getEntity() instanceof StalkerEntity && event.getEntity().level() instanceof ServerLevel level) {
            StalkerWorld world = StalkerWorld.get(level);
            if (world.naturalSpawns()) {
                world.setNaturalSpawns(false);
                for (ServerPlayer p : level.players()) p.sendSystemMessage(net.minecraft.network.chat.Component.literal("O silêncio voltou... por enquanto."));
            }
        }
    }

    private static final int STALK_MIN = 6000, STALK_MAX = 18000;     // 5 a 15 minutos
    private static final int ATTACK_MIN = 8400, ATTACK_MAX = 24000;   // 7 a 20 minutos

    /**
     * Depois da transformação, stalkers surgem sozinhos até que um deles seja morto:
     * um para stalkear (a cada 5-15 min) e outro momento para atacar (a cada 7-20 min).
     */
    @SubscribeEvent public static void naturalStalkers(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 100 != 77) return;
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD || player.isSpectator()) return;
        StalkerWorld world = StalkerWorld.get(level);
        if (!world.isTransformed() || !world.naturalSpawns()) return;
        long now = level.getGameTime();
        if (world.nextStalk() == 0L) world.setNextStalk(now + STALK_MIN + level.random.nextInt(STALK_MAX - STALK_MIN));
        if (world.nextAttack() == 0L) world.setNextAttack(now + ATTACK_MIN + level.random.nextInt(ATTACK_MAX - ATTACK_MIN));

        if (now >= world.nextStalk()) {
            if (spawnStalker(level, player, 40.0D, 56.0D, false) != null || existingNearby(level, player) != null) {
                world.setNextStalk(now + STALK_MIN + level.random.nextInt(STALK_MAX - STALK_MIN));
            }
        }
        if (now >= world.nextAttack()) {
            StalkerEntity existing = existingNearby(level, player);
            if (existing != null) existing.setTarget(player);
            else {
                StalkerEntity fresh = spawnStalker(level, player, 28.0D, 40.0D, true);
                if (fresh == null) return; // sem lugar agora: tenta de novo na próxima checagem
            }
            world.setNextAttack(now + ATTACK_MIN + level.random.nextInt(ATTACK_MAX - ATTACK_MIN));
        }
    }

    private static StalkerEntity existingNearby(ServerLevel level, ServerPlayer player) {
        List<StalkerEntity> list = level.getEntitiesOfClass(StalkerEntity.class, player.getBoundingBox().inflate(160.0D));
        return list.isEmpty() ? null : list.get(0);
    }

    /** Cria um stalker (25% aranha) numa posição de superfície a essa distância do jogador; no modo ataque já vai atrás dele. */
    private static StalkerEntity spawnStalker(ServerLevel level, ServerPlayer player, double min, double max, boolean attack) {
        if (existingNearby(level, player) != null) return null;
        return spawnStalkerForced(level, player, min, max, attack);
    }

    private static StalkerEntity spawnStalkerForced(ServerLevel level, ServerPlayer player, double min, double max, boolean attack) {
        double angle = level.random.nextDouble() * Math.PI * 2.0D;
        double dist = min + level.random.nextDouble() * (max - min);
        BlockPos column = BlockPos.containing(player.getX() + Math.cos(angle) * dist, 0, player.getZ() + Math.sin(angle) * dist);
        if (!level.hasChunkAt(column)) return null;
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        if (!level.getBlockState(pos.below()).isSolidRender(level, pos.below()) || !level.getFluidState(pos).isEmpty()) return null;
        var type = level.random.nextInt(4) == 0 ? ModEntities.SPIDER_STALKER.get() : ModEntities.STALKER.get();
        StalkerEntity stalker = (StalkerEntity) type.create(level);
        if (stalker == null) return null;
        stalker.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        stalker.setPersistenceRequired();
        level.addFreshEntity(stalker);
        if (attack) stalker.setTarget(player);
        return stalker;
    }

    /** Armadura de netherite: cada peça reduz 18,75% do dano (conjunto completo = 75%). */
    @SubscribeEvent public static void netheriteArmor(LivingHurtEvent event) {
        int pieces = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (event.getEntity().getItemBySlot(slot).getItem() instanceof ArmorItem armor && armor.getMaterial() == ArmorMaterials.NETHERITE) pieces++;
        }
        if (pieces > 0) event.setAmount(event.getAmount() * (1.0F - 0.1875F * pieces));
    }

    // ---- comando de teste/diagnóstico: /stalkerevent status|enable|stalk|attack ----
    @SubscribeEvent public static void commands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("stalkerevent").requires(src -> src.hasPermission(2))
                .then(Commands.literal("status").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    ServerLevel level = p.serverLevel();
                    StalkerWorld w = StalkerWorld.get(level);
                    long now = level.getGameTime();
                    ctx.getSource().sendSuccess(() -> Component.literal("Transformado: " + w.isTransformed() + " | surgimentos naturais: " + w.naturalSpawns()
                            + " | stalkear em " + Math.max(0, (w.nextStalk() - now) / 20) + "s | atacar em " + Math.max(0, (w.nextAttack() - now) / 20)
                            + "s | stalker por perto: " + (existingNearby(level, p) != null)), false);
                    return 1;
                }))
                .then(Commands.literal("enable").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    ServerLevel level = p.serverLevel();
                    StalkerWorld w = StalkerWorld.get(level);
                    w.setTransformed(true);
                    w.setNaturalSpawns(true);
                    w.setNextStalk(level.getGameTime() + 600L);
                    w.setNextAttack(level.getGameTime() + 1200L);
                    ctx.getSource().sendSuccess(() -> Component.literal("Surgimentos naturais ativados: stalkear em 30s, atacar em 60s."), true);
                    return 1;
                }))
                .then(Commands.literal("stalk").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    boolean ok = spawnStalkerForced(p.serverLevel(), p, 40.0D, 56.0D, false) != null;
                    ctx.getSource().sendSuccess(() -> Component.literal(ok ? "Stalker surgiu para stalkear." : "Sem lugar para surgir agora, tente de novo."), false);
                    return 1;
                }))
                .then(Commands.literal("attack").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    boolean ok = spawnStalkerForced(p.serverLevel(), p, 28.0D, 40.0D, true) != null;
                    ctx.getSource().sendSuccess(() -> Component.literal(ok ? "Stalker surgiu para atacar." : "Sem lugar para surgir agora, tente de novo."), false);
                    return 1;
                })));
    }
}
