package br.codex.parasiteassistant.dimension;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.util.RandomSource;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** Gerador procedural das dimensões distorcidas: cada "kind" é uma estética (veja {@link DimensionBuilders}). */
public class DistortedGenerator extends ChunkGenerator {
    public static final Codec<DistortedGenerator> CODEC = RecordCodecBuilder.create(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.getBiomeSource()),
            Codec.STRING.fieldOf("kind").forGetter(g -> g.kind)).apply(i, DistortedGenerator::new));

    private final String kind;

    public DistortedGenerator(BiomeSource biomeSource, String kind) {
        super(biomeSource);
        this.kind = kind;
    }

    @Override protected Codec<? extends ChunkGenerator> codec() { return CODEC; }
    @Override public void applyCarvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes, StructureManager structures,
                                       ChunkAccess chunk, GenerationStep.Carving step) { }
    @Override public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState random, ChunkAccess chunk) { }

    @Override public void spawnOriginalMobs(WorldGenRegion region) {
        if (!"old".equals(kind)) return;
        var cp = region.getCenter();
        var biome = region.getBiome(cp.getWorldPosition().atY(region.getMaxBuildHeight() - 1));
        WorldgenRandom rand = new WorldgenRandom(new LegacyRandomSource(RandomSource.create().nextLong()));
        rand.setDecorationSeed(region.getSeed(), cp.getMinBlockX(), cp.getMinBlockZ());
        NaturalSpawner.spawnMobsForChunkGeneration(region, biome, cp, rand);
    }

    @Override public int getGenDepth() { return 256; }
    @Override public int getSeaLevel() { return 62; }
    @Override public int getMinY() { return 0; }

    @Override public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState random,
                                                                   StructureManager structures, ChunkAccess chunk) {
        DimensionBuilders.build(kind, chunk, this, random);
        return CompletableFuture.completedFuture(chunk);
    }

    @Override public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        return DimensionBuilders.baseHeight(kind, x, z);
    }

    @Override public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        return new NoiseColumn(level.getMinBuildHeight(), new BlockState[]{Blocks.AIR.defaultBlockState()});
    }

    @Override public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) { info.add("Distorted: " + kind); }
}
