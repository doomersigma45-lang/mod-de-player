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
    public static int convert(ServerLevel level, LevelChunk chunk, boolean water, boolean revertWater, boolean land, boolean live, int max) {
        Predicate<BlockState> interesting = s -> (water && s.is(Blocks.WATER)) || (revertWater && s.is(ModFluids.DARK_BLOCK.get())) || (land && isLand(s));
        LevelChunkSection[] sections = chunk.getSections();
        int minSection = chunk.getMinSection();
        int baseX = chunk.getPos().getMinBlockX(), baseZ = chunk.getPos().getMinBlockZ();
        int changed = 0;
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
                        else if (land) {
                            if (st.is(BlockTags.LEAVES)) ns = Blocks.AIR.defaultBlockState();
                            else if (st.is(Blocks.DIRT) || st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.PODZOL) || st.is(Blocks.MYCELIUM)) ns = Blocks.COARSE_DIRT.defaultBlockState();
                        }
                        if (ns == null) continue;
                        BlockPos p = new BlockPos(baseX + x, (minSection + i) * 16 + y, baseZ + z);
                        if (live) level.setBlock(p, ns, 2); else chunk.setBlockState(p, ns, false);
                        changed++;
                    }
        }
        return changed;
    }

    /** Chunks novas (e antigas que carregam depois) já nascem corrompidas quando o mundo está corrompido. */
    @SubscribeEvent public static void chunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)) return;
        StalkerWorld world = StalkerWorld.get(level);
        int step = CorruptionEvents.step(world);
        if (step < 2) return;
        convert(level, chunk, world.isTransformed() || CorruptionEvents.terror, false, true, false, Integer.MAX_VALUE);
    }

    private WorldCorruption() { }
}
