package br.codex.parasiteassistant.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.BowItem;

import java.util.EnumSet;

/** Com um arco na mão principal, atira no alvo à distância (perto disso, usa o corpo a corpo). */
public class BowAttackGoal extends Goal {
    private static final double MIN_DIST_SQR = 7.0D * 7.0D;
    private static final double SHOOT_DIST_SQR = 28.0D * 28.0D;
    private static final double HOLD_DIST_SQR = 18.0D * 18.0D;

    private final ParasitePlayerEntity mob;
    private int cooldown;
    private int seeTime;

    public BowAttackGoal(ParasitePlayerEntity mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override public boolean canUse() {
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive() && mob.getMainHandItem().getItem() instanceof BowItem
                && mob.distanceToSqr(target) >= MIN_DIST_SQR;
    }

    @Override public boolean canContinueToUse() { return canUse(); }

    @Override public void start() { cooldown = 10; seeTime = 0; }

    @Override public void stop() { seeTime = 0; mob.getNavigation().stop(); }

    @Override public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null) return;
        double dist = mob.distanceToSqr(target);
        boolean see = mob.getSensing().hasLineOfSight(target);
        seeTime = see ? Math.min(seeTime + 1, 100) : 0;
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (dist <= HOLD_DIST_SQR && seeTime >= 10) mob.getNavigation().stop();
        else mob.getNavigation().moveTo(target, 1.1D);
        if (--cooldown <= 0 && see && dist <= SHOOT_DIST_SQR) {
            mob.fireBowAt(target);
            cooldown = 25;
        }
    }
}
