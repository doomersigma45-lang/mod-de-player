package br.codex.parasiteassistant.entity.dream;

import br.codex.parasiteassistant.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Slenderman: assiste de longe, se teletransporta na frente do jogador e o agarra. */
public class SlenderEntity extends DreamMob {
    private static final EntityDataAccessor<Boolean> ANGRY = SynchedEntityData.defineId(SlenderEntity.class, EntityDataSerializers.BOOLEAN);
    private int cooldown = 300, grab;
    private boolean attacking;
    private double gx, gy, gz;

    public SlenderEntity(EntityType<? extends SlenderEntity> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 450.0D).add(Attributes.ATTACK_DAMAGE, 80.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D).add(Attributes.FOLLOW_RANGE, 64.0D).add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ANGRY, false);
    }

    public boolean isAngry() { return entityData.get(ANGRY); }

    private boolean teleportNear(Player t, double dist, boolean front) {
        for (int i = 0; i < 12; i++) {
            Vec3 dir = front ? t.getLookAngle().multiply(1, 0, 1).normalize()
                    : new Vec3(Math.cos(random.nextDouble() * 6.283D), 0, Math.sin(random.nextDouble() * 6.283D));
            double x = t.getX() + dir.x * dist, z = t.getZ() + dir.z * dist;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, t.getY() + 3, z);
            for (int k = 0; k < 10 && (level().getBlockState(p).isAir() || !level().getBlockState(p.below()).blocksMotion()); k++) p.move(0, -1, 0);
            if (!level().getBlockState(p).isAir() || !level().getBlockState(p.above()).isAir() || !level().getBlockState(p.above(2)).isAir()) continue;
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.6F);
            moveTo(p.getX() + 0.5D, p.getY(), p.getZ() + 0.5D, 0.0F, 0.0F);
            getNavigation().stop();
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.6F);
            return true;
        }
        return false;
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        Player t = nearestPlayer(64.0D);
        if (t == null) { entityData.set(ANGRY, false); return; }
        setTarget(t);
        getLookControl().setLookAt(t, 60.0F, 60.0F);
        double d = distanceTo(t);
        if (grab > 0) { // agarrando: o jogador fica preso e leva o golpe no final
            t.setDeltaMovement(0, 0, 0);
            t.hurtMarked = true;
            t.teleportTo(gx, gy, gz);
            if (--grab == 0) {
                doHurtTarget(t);
                attacking = false;
                cooldown = 400 + random.nextInt(400);
                entityData.set(ANGRY, false);
                teleportNear(t, 26.0D, false);
            }
            return;
        }
        if (cooldown > 0) cooldown--;
        if (!attacking) { // observando de longe
            entityData.set(ANGRY, false);
            getNavigation().stop();
            if (d < 14.0D && random.nextInt(60) == 0) teleportNear(t, 24.0D, false);
            if (cooldown <= 0) attacking = true;
            return;
        }
        entityData.set(ANGRY, true);
        if (d > 4.0D) {
            if (random.nextInt(10) < 8 && teleportNear(t, 2.2D, true)) { playSound(ModSounds.STALKER_SCREAM.get(), 1.5F, 1.0F); return; }
            getNavigation().moveTo(t, 1.6D);
            return;
        }
        if (d <= 3.2D) { // agarra
            grab = 30;
            gx = t.getX(); gy = t.getY(); gz = t.getZ();
            t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
            playSound(ModSounds.STALKER_SCREAM.get(), 2.0F, 0.8F);
        }
    }

    @Override protected SoundEvent getAmbientSound() { return ModSounds.STALKER_IDLE.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return ModSounds.STALKER_HIT.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.STALKER_DEATH.get(); }
}
