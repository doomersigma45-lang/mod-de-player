package br.codex.parasiteassistant.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Leva o assistente até um ponto (mesa de trabalho, item no chão) e executa a ação ao chegar. */
public class ErrandGoal extends Goal {
    private final ParasitePlayerEntity mob;
    private int repath;

    public ErrandGoal(ParasitePlayerEntity mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override public boolean canUse() { return mob.getErrandPos() != null && !mob.isTerrorMode() && mob.getTarget() == null; }

    @Override public boolean canContinueToUse() { return canUse(); }

    @Override public void stop() { mob.getNavigation().stop(); }

    @Override public void tick() {
        BlockPos p = mob.getErrandPos();
        if (p == null) return;
        Vec3 c = Vec3.atCenterOf(p);
        mob.getLookControl().setLookAt(c.x, c.y, c.z);
        if (mob.getEyePosition().distanceTo(c) <= mob.getErrandReach() + 0.8D || mob.position().distanceTo(c) <= mob.getErrandReach()) {
            mob.getNavigation().stop();
            mob.finishErrand(true);
            return;
        }
        if (mob.bumpErrand() > 600) { mob.finishErrand(false); return; }
        if (--repath <= 0) { repath = 5; mob.getNavigation().moveTo(c.x, p.getY(), c.z, mob.getErrandSpeed()); }
    }
}
