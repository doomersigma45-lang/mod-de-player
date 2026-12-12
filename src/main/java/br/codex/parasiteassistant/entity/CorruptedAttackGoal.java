package br.codex.parasiteassistant.entity;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Mobs pacíficos corrompidos (sem ataque próprio) perseguem e machucam o alvo. */
public class CorruptedAttackGoal extends Goal {
    private final PathfinderMob mob;
    private final float damage;
    private int cooldown;

    public CorruptedAttackGoal(PathfinderMob mob, float damage) {
        this.mob = mob;
        this.damage = damage;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override public boolean canUse() {
        LivingEntity t = mob.getTarget();
        return t != null && t.isAlive();
    }

    @Override public boolean canContinueToUse() { return canUse(); }

    @Override public void tick() {
        LivingEntity t = mob.getTarget();
        if (t == null) return;
        mob.getLookControl().setLookAt(t, 30.0F, 30.0F);
        if (cooldown > 0) cooldown--;
        double reach = mob.getBbWidth() * 2.0D + 1.0D;
        if (mob.distanceToSqr(t) <= reach * reach) {
            if (cooldown <= 0) {
                cooldown = 20;
                mob.swing(InteractionHand.MAIN_HAND);
                t.hurt(mob.damageSources().mobAttack(mob), damage);
            }
        } else if (mob.tickCount % 5 == 0) {
            mob.getNavigation().moveTo(t, 1.3D);
        }
    }

    @Override public void stop() { mob.getNavigation().stop(); }
}
