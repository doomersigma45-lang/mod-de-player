package br.codex.parasiteassistant.entity.dream;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Eye: flutua, atravessa blocos e stalkeia o jogador (se aproxima quando ele não está olhando). */
public class EyeEntity extends DreamMob {
    private int cooldown;

    public EyeEntity(EntityType<? extends EyeEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 25.0D).add(Attributes.ATTACK_DAMAGE, 7.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D).add(Attributes.FOLLOW_RANGE, 60.0D);
    }

    @Override public void tick() {
        this.noPhysics = true;
        super.tick();
        setNoGravity(true);
    }

    @Override public boolean isPushable() { return false; }
    @Override protected void pushEntities() { }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if (cooldown > 0) cooldown--;
        Player t = nearestPlayer(60.0D);
        if (t == null) { setDeltaMovement(getDeltaMovement().scale(0.8D)); return; }
        setTarget(t);
        getLookControl().setLookAt(t, 40.0F, 40.0F);
        Vec3 to = t.getEyePosition().subtract(position().add(0.0D, getBbHeight() / 2.0D, 0.0D));
        double d = to.length();
        boolean watched = watchedBy(t);
        if (watched && d > 5.0D) {
            setDeltaMovement(getDeltaMovement().scale(0.5D)); // fica parado encarando
        } else if (d > 1.6D) {
            Vec3 step = to.scale(1.0D / d).scale(watched ? 0.08D : 0.2D);
            setDeltaMovement(getDeltaMovement().scale(0.6D).add(step));
        } else if (cooldown <= 0) {
            doHurtTarget(t);
            cooldown = 30;
        }
        move(MoverType.SELF, getDeltaMovement());
    }

    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.ENDERMAN_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDERMAN_DEATH; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.AMBIENT_CAVE.value(); }
}
