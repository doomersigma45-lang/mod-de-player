package br.codex.parasiteassistant.entity.dream;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The Rake: corre atrás do jogador e se abaixa para passar por frestas de um bloco ou meio bloco. */
public class RakeEntity extends DreamMob {
    private static final EntityDimensions CRAWL = EntityDimensions.scalable(0.6F, 0.5F);

    public RakeEntity(EntityType<? extends RakeEntity> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 35.0D).add(Attributes.ATTACK_DAMAGE, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.36D).add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.45D, true)); // corre
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9D));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override public EntityDimensions getDimensions(Pose pose) { return pose == Pose.SWIMMING ? CRAWL : super.getDimensions(pose); }

    private boolean lowAhead() {
        BlockPos front = blockPosition().relative(getDirection());
        BlockState feet = level().getBlockState(front), head = level().getBlockState(front.above());
        return feet.getCollisionShape(level(), front).isEmpty() && !head.getCollisionShape(level(), front.above()).isEmpty();
    }

    @Override public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        boolean crawl = (getTarget() != null || getNavigation().isInProgress()) && lowAhead();
        if (crawl && getPose() != Pose.SWIMMING) setPose(Pose.SWIMMING);
        else if (!crawl && getPose() == Pose.SWIMMING && level().noCollision(this, super.getDimensions(Pose.STANDING).makeBoundingBox(position()))) setPose(Pose.STANDING);
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.AMBIENT_CAVE.value(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PLAYER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PLAYER_DEATH; }
}
