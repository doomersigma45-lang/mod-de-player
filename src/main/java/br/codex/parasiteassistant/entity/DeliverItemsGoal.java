package br.codex.parasiteassistant.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Leva o que foi coletado até um baú/barril por perto ou até o dono. */
public class DeliverItemsGoal extends Goal {
    private final ParasitePlayerEntity mob;
    private BlockPos chest;
    private int timeout;
    private int repath;

    public DeliverItemsGoal(ParasitePlayerEntity mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean active() {
        return mob.isDeliverPending() && !mob.isTerrorMode() && mob.getOwner() != null;
    }

    @Override public boolean canUse() {
        if (mob.level().isClientSide || !active()) return false;
        if (!mob.stashHasItems()) { mob.clearDeliverPending(); return false; }
        return true;
    }

    @Override public boolean canContinueToUse() { return active(); }

    @Override public void start() {
        chest = mob.findStorageNearby();
        timeout = 0;
        repath = 0;
    }

    @Override public void stop() { mob.getNavigation().stop(); }

    @Override public void tick() {
        Vec3 dest = chest != null ? Vec3.atCenterOf(chest) : mob.getOwner().position();
        mob.getLookControl().setLookAt(dest.x, dest.y, dest.z);
        double reach = chest != null ? 3.0D : 2.5D;
        if (mob.position().distanceTo(dest) <= reach) {
            mob.finishDelivery(chest);
        } else if (++timeout > 400) {
            mob.finishDelivery(null); // não consegui chegar: larga aqui mesmo
        } else if (--repath <= 0) {
            repath = 10;
            mob.getNavigation().moveTo(dest.x, dest.y, dest.z, 1.2D);
        }
    }
}
