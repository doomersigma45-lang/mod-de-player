package br.codex.parasiteassistant.entity.dream;

import br.codex.parasiteassistant.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;

/** Unfortunate Development (do mod Stalker Overhaul): stalkeia de longe, atira laser e ataca de perto, quebrando os blocos da dimensão. */
public class UnfortunateEntity extends DreamMob implements GeoEntity {
    private static final EntityDataAccessor<Boolean> HUNTING = SynchedEntityData.defineId(UnfortunateEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SPOTTED = SynchedEntityData.defineId(UnfortunateEntity.class, EntityDataSerializers.BOOLEAN);

    private static final String P = "animation.creation.";
    private static final RawAnimation RUN = RawAnimation.begin().then(P + "new_run", Animation.LoopType.LOOP);
    private static final RawAnimation RUN_IDLE = RawAnimation.begin().then(P + "run_idle", Animation.LoopType.LOOP);
    private static final RawAnimation CALM_MOVE = RawAnimation.begin().then(P + "calm_move", Animation.LoopType.LOOP);
    private static final RawAnimation CALM_IDLE = RawAnimation.begin().then(P + "calm_idle", Animation.LoopType.LOOP);
    private static final RawAnimation SPOT = RawAnimation.begin().then(P + "spotted", Animation.LoopType.PLAY_ONCE);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int laserCharge, laserCooldown = 100, hitCooldown, spottedTicks;

    public UnfortunateEntity(EntityType<? extends UnfortunateEntity> type, Level level) { super(type, level); }

    /** Mais forte que um warden: 1350 de vida e 90 de dano. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 1350.0D).add(Attributes.ATTACK_DAMAGE, 90.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.5D).add(Attributes.FOLLOW_RANGE, 100.0D).add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(HUNTING, false);
        entityData.define(SPOTTED, false);
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 3, this::animate));
    }

    private PlayState animate(AnimationState<UnfortunateEntity> state) {
        boolean moving = state.isMoving();
        if (entityData.get(HUNTING)) {
            if (moving) return state.setAndContinue(RUN);
            return state.setAndContinue(entityData.get(SPOTTED) ? SPOT : RUN_IDLE);
        }
        return state.setAndContinue(moving ? CALM_MOVE : CALM_IDLE);
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    @Override protected void registerGoals() {
        goalSelector.addGoal(1, new HuntGoal());
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override public void setTarget(LivingEntity target) {
        if (target != null && getTarget() == null) spottedTicks = 45; // anima "avistou o jogador"
        super.setTarget(target);
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        entityData.set(HUNTING, getTarget() != null);
        if (spottedTicks > 0) spottedTicks--;
        entityData.set(SPOTTED, spottedTicks > 0);
    }

    /** Quebra qualquer bloco (menos bedrock), inclusive os inquebráveis da dimensão. */
    private void smash(BlockPos p) {
        BlockState s = level().getBlockState(p);
        if (s.isAir() || s.is(Blocks.BEDROCK) || !s.getFluidState().isEmpty()) return;
        level().destroyBlock(p, false);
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
                    Vec3 a = getEyePosition(), dir = t.getEyePosition().subtract(a).normalize();
                    for (int i = 1; i < 14; i++) {
                        Vec3 p = a.add(dir.scale(i * 1.3D));
                        sl.sendParticles(new DustParticleOptions(new Vector3f(1.0F, 0.1F, 0.1F), 0.8F), p.x, p.y, p.z, 1, 0, 0, 0, 0);
                    }
                }
                if (laserCharge == 0) fire(t);
                return;
            }
            if (d > 18.0D && watched) { getNavigation().stop(); return; } // fica parado, assistindo, enquanto é encarado
            if (d >= 7.0D && d <= 28.0D && laserCooldown <= 0) { laserCharge = 30; return; }
            getNavigation().moveTo(t, 1.0D);
            if (d <= 3.4D && hitCooldown <= 0) { doHurtTarget(t); hitCooldown = 15; }
        }
    }

    /** O laser destrói os blocos no caminho até o alvo e machuca quem estiver na linha. */
    private void fire(LivingEntity t) {
        Vec3 a = getEyePosition(), b = t.getEyePosition();
        Vec3 dir = b.subtract(a);
        double len = dir.length();
        if (len < 0.1D) return;
        dir = dir.scale(1.0D / len);
        for (double s = 1.0D; s <= len + 1.0D; s += 0.5D) {
            Vec3 p = a.add(dir.scale(s));
            smash(BlockPos.containing(p));
            if (s % 3.0D == 0.0D && level() instanceof ServerLevel sl) {
                sl.sendParticles(new DustParticleOptions(new Vector3f(1.0F, 0.0F, 0.0F), 1.5F), p.x, p.y, p.z, 3, 0.1, 0.1, 0.1, 0);
            }
        }
        if (hasLineOfSight(t) || distanceTo(t) < 40.0D) t.hurt(damageSources().mobAttack(this), 45.0F);
        playSound(ModSounds.UD_SPOTTED.get(), 2.0F, 1.0F);
        laserCooldown = 80 + random.nextInt(60);
    }

    @Override public void aiStep() {
        super.aiStep();
        if (level().isClientSide || tickCount % 4 != 0 || getTarget() == null) return;
        Vec3 dir = getTarget().position().subtract(position()).multiply(1, 0, 1);
        if (dir.lengthSqr() < 1.0E-4D) return;
        dir = dir.normalize();
        // anda quebrando o que estiver na frente (cabe corredores de 3 de largura e 6 de altura)
        BlockPos front = BlockPos.containing(getX() + dir.x * (getBbWidth() / 2.0D + 0.7D), getY(), getZ() + dir.z * (getBbWidth() / 2.0D + 0.7D));
        if (horizontalCollision || !level().getBlockState(front).isAir()) {
            for (int y = 0; y < 4; y++) smash(front.above(y));
        }
    }

    @Override protected SoundEvent getAmbientSound() { return ModSounds.UD_IDLE.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return ModSounds.UD_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.UD_DEATH.get(); }
}
