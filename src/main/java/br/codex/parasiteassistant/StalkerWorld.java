package br.codex.parasiteassistant;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Guarda, por mundo, se o assistente já se transformou (isso muda os eventos do mundo). */
public class StalkerWorld extends SavedData {
    private static final String NAME = "parasiteassistant_stalker";
    private boolean transformed;
    private boolean naturalSpawns;
    private long terrorStart; // tempo de jogo em que o modo terror começou (0 = não começou)
    private int clue;          // próxima pista da história
    private long corruption; // ticks acumulados de corrupção do mundo (0..CorruptionEvents.MAX)
    private long nextStalk, nextAttack; // tempo de jogo do próximo surgimento (0 = ainda não agendado)

    public static StalkerWorld get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(StalkerWorld::load, StalkerWorld::new, NAME);
    }

    private static StalkerWorld load(CompoundTag tag) {
        StalkerWorld w = new StalkerWorld();
        w.transformed = tag.getBoolean("Transformed");
        w.naturalSpawns = tag.getBoolean("NaturalSpawns");
        w.corruption = tag.getLong("Corruption");
        w.terrorStart = tag.getLong("TerrorStart");
        w.clue = tag.getInt("Clue");
        w.nextStalk = tag.getLong("NextStalk");
        w.nextAttack = tag.getLong("NextAttack");
        return w;
    }

    public long terrorStart() { return terrorStart; }
    public void setTerrorStart(long t) { terrorStart = t; setDirty(); }
    public int nextClue() { int c = clue++; setDirty(); return c; }

    public long corruption() { return corruption; }
    public void setCorruption(long v) { corruption = v; setDirty(); }

    public boolean isTransformed() { return transformed; }

    public long nextStalk() { return nextStalk; }
    public long nextAttack() { return nextAttack; }
    public void setNextStalk(long t) { nextStalk = t; setDirty(); }
    public void setNextAttack(long t) { nextAttack = t; setDirty(); }

    public boolean naturalSpawns() { return naturalSpawns; }

    public void setNaturalSpawns(boolean value) {
        naturalSpawns = value;
        setDirty();
    }

    public void setTransformed(boolean value) {
        if (value && !transformed) naturalSpawns = true; // depois da transformação, stalkers passam a surgir sozinhos
        if (!value) terrorStart = 0;
        transformed = value;
        setDirty();
    }

    @Override public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("Transformed", transformed);
        tag.putBoolean("NaturalSpawns", naturalSpawns);
        tag.putLong("Corruption", corruption);
        tag.putLong("TerrorStart", terrorStart);
        tag.putInt("Clue", clue);
        tag.putLong("NextStalk", nextStalk);
        tag.putLong("NextAttack", nextAttack);
        return tag;
    }
}
