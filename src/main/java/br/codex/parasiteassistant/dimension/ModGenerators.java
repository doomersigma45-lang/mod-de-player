package br.codex.parasiteassistant.dimension;

import br.codex.parasiteassistant.ParasiteAssistant;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraftforge.registries.DeferredRegister;

public final class ModGenerators {
    public static final DeferredRegister<Codec<? extends ChunkGenerator>> CODECS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, ParasiteAssistant.MODID);

    static {
        CODECS.register("distorted", () -> DistortedGenerator.CODEC);
    }

    private ModGenerators() { }
}
