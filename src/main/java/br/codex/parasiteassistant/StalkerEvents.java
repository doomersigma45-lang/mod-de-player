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

import java.util.List;

/** Eventos do mundo depois que o assistente se transforma. */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID)
public class StalkerEvents {
    /** Pillagers e variantes param de surgir naturalmente (patrulhas, spawn natural e postos). */
    @SubscribeEvent public static void noRaiders(MobSpawnEvent.FinalizeSpawn event) {
        if (!(event.getLevel().getLevel() instanceof ServerLevel level)) return;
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
}
