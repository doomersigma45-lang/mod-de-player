package br.codex.parasiteassistant.entity.dream;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Base dos mobs únicos das dimensões de sonho: não somem sozinhos e avisam o gerenciador quando morrem. */
public abstract class DreamMob extends Monster {
    protected DreamMob(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        setPersistenceRequired();
    }

    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) DreamMobs.died(this);
    }

    /** O jogador está olhando para este mob? */
    protected boolean watchedBy(Player p) {
        Vec3 to = getEyePosition().subtract(p.getEyePosition());
        double d = to.length();
        if (d < 1.0E-4D) return true;
        return p.getViewVector(1.0F).dot(to.scale(1.0D / d)) > 0.93D && p.hasLineOfSight(this);
    }

    /** Jogador sobrevivente mais próximo (ignora criativo e espectador). */
    protected Player nearestPlayer(double range) {
        Player best = null;
        double bd = range * range;
        for (Player p : level().players()) {
            if (p.isSpectator() || p.isCreative() || !p.isAlive()) continue;
            double d = p.distanceToSqr(this);
            if (d < bd) { bd = d; best = p; }
        }
        return best;
    }
}
