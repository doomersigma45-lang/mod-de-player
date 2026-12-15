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
    /** 0 = aproxima sem ser visto, 1 = parado encarando o jogador que o viu, 2 = perseguição. */
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(UnfortunateEntity.class, EntityDataSerializers.INT);
    private static final int APPROACH = 0, FREEZE = 1, CHASE = 2;

    private static final String P = "animation.creation.";
    private static final RawAnimation RUN = RawAnimation.begin().then(P + "new_run", Animation.LoopType.LOOP);
    private static final RawAnimation RUN_IDLE = RawAnimation.begin().then(P + "run_idle", Animation.LoopType.LOOP);
    private static final RawAnimation CALM_MOVE = RawAnimation.begin().then(P + "calm_move", Animation.LoopType.LOOP);
    private static final RawAnimation CALM_IDLE = RawAnimation.begin().then(P + "calm_idle", Animation.LoopType.LOOP);
    private static final RawAnimation SPOT = RawAnimation.begin().then(P + "spotted", Animation.LoopType.PLAY_ONCE);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int laserCharge, laserCooldown = 100, hitCooldown, unwatched, chaseSoundCd, pathCd, climbSmash;
    private double freezeDist;
    private boolean pathOk, climbing;

    public UnfortunateEntity(EntityType<? extends UnfortunateEntity> type, Level level) { super(type, level); }

    /** Mais forte que um warden: 1350 de vida e 90 de dano. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 1350.0D).add(Attributes.ATTACK_DAMAGE, 90.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.5D).add(Attributes.FOLLOW_RANGE, 100.0D).add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(STATE, APPROACH);
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 3, this::animate));
    }

    private PlayState animate(AnimationState<UnfortunateEntity> state) {
        int st = entityData.get(STATE);
        boolean moving = state.isMoving();
        if (st == FREEZE) return state.setAndContinue(SPOT);
        if (st == CHASE) return state.setAndContinue(moving ? RUN : RUN_IDLE);
        return state.setAndContinue(moving ? CALM_MOVE : CALM_IDLE);
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    @Override protected void registerGoals() { goalSelector.addGoal(1, new HuntGoal()); }

    private int state() { return entityData.get(STATE); }
    private void setState(int v) { entityData.set(STATE, v); }

    private void startChase() {
        setState(CHASE);
        chaseSoundCd = 0;
        laserCooldown = Math.max(laserCooldown, 60);
        getNavigation().stop();
    }

    /** Percebe o jogador mais próximo de longe e através de blocos (sem precisar de linha de visão). */
    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 5 != 0) return;
        Player p = nearestPlayer(100.0D);
        if (p == null) {
            if (getTarget() != null) { setTarget(null); setState(APPROACH); }
        } else if (p != getTarget()) {
            setTarget(p);
            setState(APPROACH);
        }
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && state() != CHASE && getTarget() != null) startChase();
        return super.hurt(source, amount);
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
            double d = distanceTo(t);
            if (hitCooldown > 0) hitCooldown--;
            if (laserCooldown > 0) laserCooldown--;
            boolean watched = t instanceof Player p && watchedBy(p);
            int st = state();
            if (st == APPROACH) {
                if (watched) { // foi visto: congela encarando o jogador
                    setState(FREEZE);
                    freezeDist = d;
                    unwatched = 0;
                    getNavigation().stop();
                    playSound(ModSounds.UD_SPOTTED.get(), 3.0F, 1.0F);
                } else {
                    walk(t, 0.9D);
                }
                return;
            }
            getLookControl().setLookAt(t, 40.0F, 40.0F);
            if (st == FREEZE) {
                getNavigation().stop();
                setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
                yBodyRot = yHeadRot;
                unwatched = watched ? 0 : unwatched + 1;
                // se o jogador se afastar, se aproximar ou parar de olhar, ele ataca
                if (unwatched > 6 || Math.abs(d - freezeDist) > 2.0D) startChase();
                return;
            }
            if (--chaseSoundCd <= 0) { playSound(ModSounds.UD_CHASE.get(), 4.0F, 1.0F); chaseSoundCd = 160 + random.nextInt(120); }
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
            if (d >= 7.0D && d <= 28.0D && laserCooldown <= 0 && hasLineOfSight(t)) { laserCharge = 30; return; }
            walk(t, 1.35D);
            if (d <= 3.4D && hitCooldown <= 0) { doHurtTarget(t); hitCooldown = 15; }
        }
    }

    /** Anda até o alvo; se não houver caminho (jogador atrás de blocos), vai em linha reta e abre caminho. */
    private void walk(LivingEntity t, double speed) {
        if (tryClimb(t)) return;
        if (--pathCd <= 0) { pathOk = getNavigation().moveTo(t, speed); pathCd = 10; }
        if (!pathOk) getMoveControl().setWantedPosition(t.getX(), t.getY(), t.getZ(), speed);
    }

    /** Só escala quando o jogador está bem acima; quebra apenas o bloco que bloqueia a subida. */
    private boolean tryClimb(LivingEntity t) {
        double dy = t.getY() - getY();
        double hd = Math.hypot(t.getX() - getX(), t.getZ() - getZ());
        boolean want = hd < 14.0D && (dy > 5.0D || (climbing && dy > 0.5D));
        if (!want) { climbing = false; return false; }
        if (!horizontalCollision) {
            climbing = false; // ainda não chegou na parede: vai reto até ela
            getMoveControl().setWantedPosition(t.getX(), getY(), t.getZ(), 1.2D);
            return true;
        }
        climbing = true;
        getNavigation().stop();
        Vec3 m = getDeltaMovement();
        setDeltaMovement(m.x * 0.5D, 0.28D, m.z * 0.5D);
        fallDistance = 0.0F;
        getMoveControl().setWantedPosition(t.getX(), getY(), t.getZ(), 0.6D);
        if (++climbSmash >= 3) {
            climbSmash = 0;
            double hw = getBbWidth() / 2.0D - 0.05D, y = getBoundingBox().maxY + 0.15D;
            for (double ox : new double[] { 0.0D, -hw, hw }) {
                for (double oz : new double[] { 0.0D, -hw, hw }) {
                    BlockPos bp = BlockPos.containing(getX() + ox, y, getZ() + oz);
                    BlockState bs = level().getBlockState(bp);
                    if (!bs.isAir() && !bs.is(Blocks.BEDROCK) && bs.getFluidState().isEmpty()) { level().destroyBlock(bp, false); return true; }
                }
            }
        }
        return true;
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
        if (level().isClientSide || tickCount % 4 != 0 || getTarget() == null || climbing || state() == FREEZE) return;
        Vec3 dir = getTarget().position().subtract(position()).multiply(1, 0, 1);
        if (dir.lengthSqr() < 1.0E-4D) return;
        dir = dir.normalize();
        // anda quebrando o que estiver na frente (cabe corredores de 3 de largura e 6 de altura)
        BlockPos front = BlockPos.containing(getX() + dir.x * (getBbWidth() / 2.0D + 0.7D), getY(), getZ() + dir.z * (getBbWidth() / 2.0D + 0.7D));
        if (horizontalCollision || (!pathOk && !level().getBlockState(front).isAir())) {
            for (int y = 0; y < 4; y++) smash(front.above(y));
        }
    }

    @Override protected SoundEvent getHurtSound(DamageSource s) { return ModSounds.UD_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.UD_DEATH.get(); }
}
