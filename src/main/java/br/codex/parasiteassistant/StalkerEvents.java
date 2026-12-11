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

    /** Stalkers surgem sozinhos para perseguir ou atacar o jogador, até que um deles seja morto. */
    @SubscribeEvent public static void naturalStalkers(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 200 != 77) return;
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD || player.isCreative() || player.isSpectator()) return;
        StalkerWorld world = StalkerWorld.get(level);
        if (!world.isTransformed() || !world.naturalSpawns()) return;
        if (level.random.nextInt(12) != 0) return; // em média a cada ~2 minutos
        if (!level.getEntitiesOfClass(StalkerEntity.class, player.getBoundingBox().inflate(160.0D)).isEmpty()) return;
        double angle = level.random.nextDouble() * Math.PI * 2.0D;
        double dist = 40.0D + level.random.nextDouble() * 16.0D;
        BlockPos column = BlockPos.containing(player.getX() + Math.cos(angle) * dist, 0, player.getZ() + Math.sin(angle) * dist);
        if (!level.hasChunkAt(column)) return;
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        if (!level.getBlockState(pos.below()).isSolidRender(level, pos.below()) || !level.getFluidState(pos).isEmpty()) return;
        var type = level.random.nextInt(4) == 0 ? ModEntities.SPIDER_STALKER.get() : ModEntities.STALKER.get();
        StalkerEntity stalker = (StalkerEntity) type.create(level);
        if (stalker == null) return;
        stalker.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        stalker.setPersistenceRequired();
        level.addFreshEntity(stalker);
    }

    /**
     * Armadura de netherite: cada peça reduz 18,75% do dano (conjunto completo = 75%).
     * Com o conjunto completo, golpes que matam de um ou poucos hits (dano bruto de 50% da vida máxima ou mais)
     * são anulados em silêncio. Dano do vazio e de /kill continua valendo.
     */
    @SubscribeEvent public static void netheriteArmor(LivingHurtEvent event) {
        int pieces = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (event.getEntity().getItemBySlot(slot).getItem() instanceof ArmorItem armor && armor.getMaterial() == ArmorMaterials.NETHERITE) pieces++;
        }
        if (pieces == 0) return;
        var victim = event.getEntity();
        if (pieces == 4 && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
                && event.getAmount() >= victim.getMaxHealth() * 0.5F) {
            event.setCanceled(true);
            return;
        }
        event.setAmount(event.getAmount() * (1.0F - 0.1875F * pieces));
    }
}
