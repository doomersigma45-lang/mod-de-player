package br.codex.parasiteassistant;

import br.codex.parasiteassistant.fluid.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.function.Predicate;

/** Troca de blocos da corrupção: água -> líquido negro, terra -> terra infertil, folhas somem. */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID)
public final class WorldCorruption {
    private static boolean isLand(BlockState s) {
        return s.is(Blocks.DIRT) || s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.PODZOL) || s.is(Blocks.MYCELIUM) || s.is(BlockTags.LEAVES);
    }

    /** Converte blocos de uma chunk (no máximo {@code max} trocas). Retorna quantos blocos foram trocados. */
    public static int convert(ServerLevel level, LevelChunk chunk, boolean water, boolean revertWater, boolean land, boolean live, int max, int landMax) {
        if (level.dimension() != net.minecraft.world.level.Level.OVERWORLD) return 0;
        Predicate<BlockState> interesting = s -> (water && s.is(Blocks.WATER)) || (revertWater && s.is(ModFluids.DARK_BLOCK.get())) || (land && landMax > 0 && isLand(s));
        LevelChunkSection[] sections = chunk.getSections();
        int minSection = chunk.getMinSection();
        int baseX = chunk.getPos().getMinBlockX(), baseZ = chunk.getPos().getMinBlockZ();
        int changed = 0, landChanged = 0;
        for (int i = 0; i < sections.length && changed < max; i++) {
            LevelChunkSection sec = sections[i];
            if (sec == null || sec.hasOnlyAir() || !sec.maybeHas(interesting)) continue;
            for (int y = 0; y < 16 && changed < max; y++)
                for (int z = 0; z < 16; z++)
                    for (int x = 0; x < 16; x++) {
                        BlockState st = sec.getBlockState(x, y, z);
                        BlockState ns = null;
                        if (water && st.is(Blocks.WATER)) ns = ModFluids.DARK_BLOCK.get().defaultBlockState();
                        else if (revertWater && st.is(ModFluids.DARK_BLOCK.get())) ns = Blocks.WATER.defaultBlockState();
                        else if (land && landChanged < landMax) {
                            if (st.is(BlockTags.LEAVES)) ns = Blocks.AIR.defaultBlockState();
                            else if (st.is(Blocks.DIRT) || st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.PODZOL) || st.is(Blocks.MYCELIUM)) ns = Blocks.COARSE_DIRT.defaultBlockState();
                        }
                        if (ns == null) continue;
                        if (!st.is(Blocks.WATER) && !st.is(ModFluids.DARK_BLOCK.get())) landChanged++;
                        BlockPos p = new BlockPos(baseX + x, (minSection + i) * 16 + y, baseZ + z);
                        if (live) level.setBlock(p, ns, 2); else chunk.setBlockState(p, ns, false);
                        changed++;
                    }
        }
        return changed;
    }

    private static final java.util.Queue<Object[]> NEW_CHUNKS = new java.util.concurrent.ConcurrentLinkedQueue<>();

    /** Só chunks NOVAS entram na fila (as antigas se corrompem devagar); a troca roda no tick do servidor, nunca durante o carregamento. */
    @SubscribeEvent public static void chunkLoad(ChunkEvent.Load event) {
        if (!event.isNewChunk() || !(event.getLevel() instanceof ServerLevel level)) return;
        NEW_CHUNKS.add(new Object[]{level, event.getChunk().getPos()});
    }

    @SubscribeEvent public static void processNew(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        for (int i = 0; i < 2; i++) {
            Object[] item = NEW_CHUNKS.poll();
            if (item == null) return;
            ServerLevel level = (ServerLevel) item[0];
            net.minecraft.world.level.ChunkPos pos = (net.minecraft.world.level.ChunkPos) item[1];
            StalkerWorld world = StalkerWorld.get(level);
            if (CorruptionEvents.step(world) < 2) continue;
            LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
            if (chunk != null) convert(level, chunk, world.isTransformed() || CorruptionEvents.terror, false, true, true, Integer.MAX_VALUE, Integer.MAX_VALUE);
        }
    }

    private WorldCorruption() { }
}
