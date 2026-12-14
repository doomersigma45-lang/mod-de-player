package br.codex.parasiteassistant.entity.dream;

import br.codex.parasiteassistant.ModSounds;
import org.joml.Vector3f;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Unfortunate Development (do mod Stalker Overhaul): stalkeia de longe, atira laser e ataca de perto, quebrando blocos no caminho. */
public class UnfortunateEntity extends DreamMob {
    private int laserCharge, laserCooldown = 100, hitCooldown;

    public UnfortunateEntity(EntityType<? extends UnfortunateEntity> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 500.0D).add(Attributes.ATTACK_DAMAGE, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.5D).add(Attributes.FOLLOW_RANGE, 100.0D).add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(1, new HuntGoal());
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    private class HuntGoal extends Goal {
        HuntGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override public boolean canUse() { return getTarget() != null && getTarget().isAlive(); }

        @Override public void stop() { getNavigation().stop(); laserCharge = 0; }

        @Override public void tick() {
            LivingEntity t = getTarget();
            if (t == null) return;
            getLookControl().setLookAt(t, 40.0F, 40.0F);
            double d = distanceTo(t);
            if (hitCooldown > 0) hitCooldown--;
            if (laserCooldown > 0) laserCooldown--;
            boolean watched = t instanceof Player p && watchedBy(p);
            if (laserCharge > 0) { // carregando o laser: fica parado
                getNavigation().stop();
                laserCharge--;
                if (level() instanceof ServerLevel sl) {
                    Vec3 a = getEyePosition(), b = t.getEyePosition();
                    Vec3 dir = b.subtract(a).normalize();
                    for (int i = 1; i < 12; i++) {
                        Vec3 p = a.add(dir.scale(i * Math.min(1.5D, d / 12.0D)));
                        sl.sendParticles(new DustParticleOptions(new Vector3f(1.0F, 0.1F, 0.1F), 0.8F), p.x, p.y, p.z, 1, 0, 0, 0, 0);
                    }
                }
                if (laserCharge == 0 && hasLineOfSight(t)) {
                    t.hurt(damageSources().mobAttack(UnfortunateEntity.this), 8.0F);
                    playSound(ModSounds.UD_SPOTTED.get(), 2.0F, 1.0F);
                    laserCooldown = 80 + random.nextInt(60);
                }
                return;
            }
            if (d > 18.0D && watched) { getNavigation().stop(); return; } // fica parado, assistindo, enquanto é encarado
            if (d >= 7.0D && d <= 26.0D && laserCooldown <= 0 && hasLineOfSight(t)) { laserCharge = 30; return; }
            getNavigation().moveTo(t, 1.0D);
            if (d <= 3.0D && hitCooldown <= 0) { doHurtTarget(t); hitCooldown = 15; }
        }
    }

    @Override public void aiStep() {
        super.aiStep();
        if (level().isClientSide || tickCount % 8 != 0 || getTarget() == null || !horizontalCollision) return;
        Vec3 dir = getTarget().position().subtract(position()).multiply(1, 0, 1).normalize();
        BlockPos front = BlockPos.containing(getX() + dir.x * (getBbWidth() / 2.0D + 0.6D), getY(), getZ() + dir.z * (getBbWidth() / 2.0D + 0.6D));
        for (int y = 0; y < 3; y++) {
            BlockPos p = front.above(y);
            BlockState s = level().getBlockState(p);
            if (!s.isAir() && s.getFluidState().isEmpty() && s.getDestroySpeed(level(), p) >= 0.0F && s.getDestroySpeed(level(), p) < 50.0F) level().destroyBlock(p, false);
        }
    }

    @Override protected SoundEvent getAmbientSound() { return ModSounds.UD_IDLE.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return ModSounds.UD_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.UD_DEATH.get(); }
}
