package br.codex.parasiteassistant;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Guarda, por mundo, se o assistente já se transformou (isso muda os eventos do mundo). */
public class StalkerWorld extends SavedData {
    private static final String NAME = "parasiteassistant_stalker";
    private boolean transformed;
    private boolean naturalSpawns;

    public static StalkerWorld get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(StalkerWorld::load, StalkerWorld::new, NAME);
    }

    private static StalkerWorld load(CompoundTag tag) {
        StalkerWorld w = new StalkerWorld();
        w.transformed = tag.getBoolean("Transformed");
        w.naturalSpawns = tag.getBoolean("NaturalSpawns");
        return w;
    }

    public boolean isTransformed() { return transformed; }

    public boolean naturalSpawns() { return naturalSpawns; }

    public void setNaturalSpawns(boolean value) {
        naturalSpawns = value;
        setDirty();
    }

    public void setTransformed(boolean value) {
        if (value && !transformed) naturalSpawns = true; // depois da transformação, stalkers passam a surgir sozinhos
        transformed = value;
        setDirty();
    }

    @Override public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("Transformed", transformed);
        tag.putBoolean("NaturalSpawns", naturalSpawns);
        return tag;
    }
}
