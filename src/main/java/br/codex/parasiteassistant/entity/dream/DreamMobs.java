package br.codex.parasiteassistant.entity.dream;

import br.codex.parasiteassistant.ParasiteAssistant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Gerencia os mobs únicos das dimensões: só existe UM de cada; se morrer, ressurge depois de alguns minutos. */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID)
public final class DreamMobs {
    /** mob -> dimensão onde mora */
    public static final Map<String, String> HOME = Map.of(
            "dream_man", "dreamcore", "eye", "dreamcore",
            "slenderman", "fogcore", "rake", "fogcore",
            "herobrine", "terror", "unfortunate_development", "industrial_hell");

    public static final class Data extends SavedData {
        final Map<String, UUID> uuid = new HashMap<>();
        final Map<String, Long> seen = new HashMap<>(), next = new HashMap<>();

        static Data load(CompoundTag tag) {
            Data d = new Data();
            for (String id : HOME.keySet()) {
                if (tag.hasUUID("u_" + id)) d.uuid.put(id, tag.getUUID("u_" + id));
                d.seen.put(id, tag.getLong("s_" + id));
                d.next.put(id, tag.getLong("n_" + id));
            }
            return d;
        }

        @Override public CompoundTag save(CompoundTag tag) {
            uuid.forEach((k, v) -> tag.putUUID("u_" + k, v));
            seen.forEach((k, v) -> tag.putLong("s_" + k, v));
            next.forEach((k, v) -> tag.putLong("n_" + k, v));
            return tag;
        }
    }

    static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, "parasiteassistant_dreammobs");
    }

    static String idOf(Entity e) {
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        return key == null ? "" : key.getPath();
    }

    /** Chamado quando um mob único morre: agenda o ressurgimento (3 a 6 minutos). */
    static void died(DreamMob mob) {
        if (!(mob.level() instanceof ServerLevel level)) return;
        String id = idOf(mob);
        if (!HOME.containsKey(id)) return;
        Data d = data(level.getServer());
        d.uuid.remove(id);
        d.next.put(id, level.getGameTime() + 3600L + level.random.nextInt(3600));
        d.setDirty();
    }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 100 != 50) return;
        MinecraftServer server = event.getServer();
        Data d = data(server);
        for (Map.Entry<String, String> e : HOME.entrySet()) {
            String id = e.getKey();
            ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(ParasiteAssistant.MODID, e.getValue())));
            if (level == null || level.players().isEmpty()) continue;
            long now = level.getGameTime();
            UUID known = d.uuid.get(id);
            if (known != null) {
                Entity existing = level.getEntity(known);
                if (existing != null && existing.isAlive()) { d.seen.put(id, now); d.setDirty(); continue; }
                if (existing == null && now - d.seen.getOrDefault(id, now) < 12000L) continue; // provavelmente numa chunk descarregada
                d.uuid.remove(id);
            }
            if (now < d.next.getOrDefault(id, 0L)) continue;
            Player p = level.players().get(level.random.nextInt(level.players().size()));
            if (p.isSpectator()) continue;
            Entity spawned = spawn(level, id, p);
            if (spawned != null) { d.uuid.put(id, spawned.getUUID()); d.seen.put(id, now); d.setDirty(); }
        }
    }

    private static Entity spawn(ServerLevel level, String id, Player p) {
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(ParasiteAssistant.MODID, id));
        if (type == null) return null;
        RandomSource r = level.random;
        boolean industrial = level.dimension().location().getPath().equals("industrial_hell");
        for (int i = 0; i < 60; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D, dist = 22 + r.nextInt(18);
            int x = (int) (p.getX() + Math.cos(a) * dist), z = (int) (p.getZ() + Math.sin(a) * dist);
            if (!level.hasChunkAt(new BlockPos(x, 64, z))) continue;
            int y = industrial ? 41 : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir() || !level.getBlockState(pos.above(2)).isAir()
                    || !level.getBlockState(pos.below()).blocksMotion()) continue;
            Entity e = type.create(level);
            if (e == null) return null;
            e.moveTo(x + 0.5D, y, z + 0.5D, r.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(e);
            return e;
        }
        return null;
    }

    private DreamMobs() { }
}
