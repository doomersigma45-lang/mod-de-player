package br.codex.parasiteassistant.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.InteractionResult;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import br.codex.parasiteassistant.network.ModNetwork;
import br.codex.parasiteassistant.network.OpenChoicePacket;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

/**
 * Forma em que o assistente se transforma ao chegar em -100 de humor: persegue o jogador de longe e ataca quando ele chega perto.
 * Mesmas habilidades do assistente (agarrar, colocar e quebrar blocos, abrir portas, nadar, -15% de dano, imune a projéteis e veneno),
 * mas quebra blocos na força bruta, corre muito rápido e não puxa o oponente.
 */
public class StalkerEntity extends Monster {
    public static final float GRAB_HIT_DAMAGE = 15.0F;
    private static final int STALK_FAR = 30, AGGRO_RANGE = 48, LOSE_RANGE = 110;

    private static final EntityDataAccessor<Boolean> DOWNED = SynchedEntityData.defineId(StalkerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDimensions DOWNED_SIZE = EntityDimensions.scalable(2.2F, 0.5F);
    private boolean executing;
    private final Map<BlockPos, Long> placed = new HashMap<>();
    private Player stalked;
    private boolean grabbing;
    private int grabTicks, grabCooldown = 60, breakCooldown, placeCooldown, stillTicks;
    private Vec3 last;
    private boolean hadTarget;
    private double speedCap = 1.4D; // velocidade máxima por tick; cai quando ele precisa construir
    private int stareCooldown = 200;

    public StalkerEntity(EntityType<? extends StalkerEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(BlockPathTypes.WATER, 0.0F);
        setPersistenceRequired();
        if (getNavigation() instanceof GroundPathNavigation ground) ground.setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 670.0D)
                .add(Attributes.MOVEMENT_SPEED, 1.0D) // ~3x a velocidade máxima de um cavalo
                .add(Attributes.ATTACK_DAMAGE, 80.0D).add(Attributes.FOLLOW_RANGE, 100.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D).add(Attributes.ARMOR, 5.0D);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        goalSelector.addGoal(2, new ChaseGoal());
        goalSelector.addGoal(3, new StalkGoal());
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 32.0F));
    }

    /** Navegação com tolerância maior nos pontos do caminho: sendo tão rápido, ele não passa direto e volta girando. */
    @Override protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level) {
        return new GroundPathNavigation(this, level) {
            { this.maxDistanceToWaypoint = 2.5F; }
        };
    }

    /** Perseguição estável: em linha reta (e freando perto) quando vê o alvo, por caminho quando não vê; golpe a até 4 blocos. */
    private class ChaseGoal extends Goal {
        private int strikeCooldown;
        ChaseGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override public boolean canUse() { LivingEntity t = getTarget(); return t != null && t.isAlive(); }
        @Override public boolean canContinueToUse() { return canUse(); }
        @Override public void stop() { getNavigation().stop(); }

        @Override public void tick() {
            LivingEntity t = getTarget();
            if (t == null) return;
            getLookControl().setLookAt(t, 40.0F, 40.0F);
            if (strikeCooldown > 0) strikeCooldown--;
            double d = distanceTo(t);
            if (grabbing) return;
            if (d <= 4.0D && strikeCooldown <= 0 && getSensing().hasLineOfSight(t)) {
                strikeCooldown = 30;
                swing(InteractionHand.MAIN_HAND);
                doHurtTarget(t);
            }
            // caminho reto até o jogador, sem pontos de caminho: vira direto para ele e freia antes de chegar
            // prevê para onde o jogador vai: mira à frente do movimento dele
            Vec3 mv = t.getDeltaMovement();
            double lead = Math.min(8.0D, d * 0.25D);
            double dx = t.getX() + mv.x * lead - getX(), dz = t.getZ() + mv.z * lead - getZ();
            double h = Math.hypot(dx, dz);
            float yaw = (float) (net.minecraft.util.Mth.atan2(dz, dx) * 57.29577951308232D) - 90.0F;
            setYRot(yaw);
            yBodyRot = yaw;
            yHeadRot = yaw;
            double speed = Math.min(speedCap, Math.max(0.0D, h - 1.2D) * 0.6D);
            Vec3 dm = getDeltaMovement();
            if (h > 1.0E-3D) setDeltaMovement(dx / h * speed, dm.y, dz / h * speed);
        }
    }

    /** Segue o jogador de longe e fica observando; se ele chegar a 18 blocos, o ataque dispara e o Stalker corre até ele. */
    private class StalkGoal extends Goal {
        StalkGoal() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override public boolean canUse() { return getTarget() == null && stalked != null && stalked.isAlive(); }
        @Override public boolean canContinueToUse() { return canUse(); }

        @Override public void tick() {
            double d = distanceTo(stalked);
            getLookControl().setLookAt(stalked, 30.0F, 30.0F);
            if (stareCooldown-- <= 0 && d < 45.0D) {
                playSound(br.codex.parasiteassistant.ModSounds.STALKER_STARE.get(), 2.0F, 1.0F);
                stareCooldown = 1200;
            }
            if (d > STALK_FAR) {
                getNavigation().moveTo(stalked, 1.0D);
            } else {
                getNavigation().stop();
            }
        }
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DOWNED, false);
    }

    public boolean isDowned() { return entityData.get(DOWNED); }
    public boolean isExecuting() { return executing; }

    /** Caído no chão depois de "morrer" para um jogador: fica imóvel e espera a decisão (finalizar ou perdoar). */
    public void down() {
        entityData.set(DOWNED, true);
        setTarget(null);
        getNavigation().stop();
        endGrab();
        setNoAi(true);
        refreshDimensions();
        playSound(br.codex.parasiteassistant.ModSounds.STALKER_DEATH.get(), 2.0F, 1.0F);
    }

    /** Finaliza de verdade: morre como se tivesse sido morto pelo jogador. */
    public void execute(Player killer) {
        executing = true;
        entityData.set(DOWNED, false);
        setNoAi(false);
        hurt(damageSources().playerAttack(killer), 100000.0F);
    }

    @Override public EntityDimensions getDimensions(Pose pose) { return isDowned() ? DOWNED_SIZE : super.getDimensions(pose); }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (DOWNED.equals(key)) refreshDimensions();
        super.onSyncedDataUpdated(key);
    }

    @Override public InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        if (isDowned()) {
            if (!level().isClientSide && player instanceof ServerPlayer sp) {
                ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new OpenChoicePacket(getId(), 0));
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override public boolean isPushable() { return !isDowned() && super.isPushable(); }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide || isDowned()) return;
        if (grabCooldown > 0) grabCooldown--;
        if (breakCooldown > 0) breakCooldown--;
        if (placeCooldown > 0) placeCooldown--;

        if (tickCount % 10 == 0) updateStalking();
        // aviso sonoro: batimentos que ficam mais fortes quando ele está perto e ainda não foi visto
        if (tickCount % 40 == 5 && getTarget() == null && stalked instanceof ServerPlayer sp && distanceTo(sp) < 70.0F && !sp.hasLineOfSight(this)) {
            sp.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, (float) Math.max(0.25D, 1.5D - distanceTo(sp) / 50.0D), 0.7F);
        }
        LivingEntity target = getTarget();
        boolean has = target != null;
        if (has && !hadTarget) playSound(br.codex.parasiteassistant.ModSounds.STALKER_SCREAM.get(), 3.0F, 1.0F); // grito ao começar a atacar
        hadTarget = has;
        if (target != null && (!target.isAlive() || target.isRemoved())) { setTarget(null); target = null; }

        Vec3 pos = position();
        if (last != null && Math.hypot(pos.x - last.x, pos.z - last.z) < 0.05D) stillTicks++; else stillTicks = 0;
        last = pos;

        if (target == null) { endGrab(); return; }
        if (isInWater() && !grabbing) { // nada mais rápido que um barco (~0,9 bloco/tick), em linha reta até o alvo
            Vec3 to = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D).subtract(position());
            double len = to.length();
            if (len > 1.5D) setDeltaMovement(to.scale(Math.min(0.9D, len * 0.5D) / len));
            else setDeltaMovement(getDeltaMovement().scale(0.5D));
            setSwimming(true);
        } else if (isSwimming() && !isInWater()) setSwimming(false);
        double dist = distanceTo(target);
        boolean see = getSensing().hasLineOfSight(target);
        grab(target, dist, see);
        if (!grabbing) terrain(target, dist);
    }

    private void updateStalking() {
        stalked = level().getNearestPlayer(getX(), getY(), getZ(), 100.0D, e -> e instanceof Player pl && !pl.isSpectator() && pl.isAlive());
        if (stalked == null) return;
        double d = distanceTo(stalked);
        if (getTarget() == null) {
            if (d < AGGRO_RANGE) setTarget(stalked);
        } else if (d > LOSE_RANGE) {
            setTarget(null);
        }
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player p && !p.isCreative() && !p.isSpectator() && getTarget() == null) setTarget(p);
        return super.hurt(source, amount);
    }

    // ---- agarrar (sem puxar) ----
    private void grab(LivingEntity target, double dist, boolean see) {
        if (grabbing) {
            getNavigation().stop();
            getLookControl().setLookAt(target, 60.0F, 60.0F);
            if (dist > 5.0D || --grabTicks <= 0) { endGrab(); return; }
            Vec3 look = getLookAngle();
            Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
            if (horizontal.lengthSqr() > 1.0E-4D) horizontal = horizontal.normalize();
            Vec3 delta = position().add(horizontal.scale(1.3D)).subtract(target.position());
            target.setDeltaMovement(delta.x * 0.5D, 0.0D, delta.z * 0.5D);
            target.hurtMarked = true;
            if (grabTicks % 6 == 0) {
                target.invulnerableTime = 0;
                target.hurt(damageSources().indirectMagic(this, this), GRAB_HIT_DAMAGE); // ignora armadura
                swing(InteractionHand.MAIN_HAND);
                playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1.2F, 0.6F);
            }
        } else if (grabCooldown <= 0 && see && dist <= 3.5D) {
            grabbing = true;
            grabTicks = 36;
            playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.2F, 0.5F);
        }
    }

    private void endGrab() {
        if (!grabbing) return;
        grabbing = false;
        grabCooldown = 160;
    }

    // ---- blocos: força bruta + ponte/coluna ----
    private boolean grief() { return level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING); }

    private boolean own(BlockPos p) {
        long now = level().getGameTime();
        placed.values().removeIf(t -> now - t > 1200L);
        return placed.containsKey(p);
    }

    private void terrain(LivingEntity target, double dist) {
        speedCap = 1.4D;
        if (horizontalCollision && onGround()) getJumpControl().jump();
        if (!grief() || dist <= 2.0D) return;
        double dx = target.getX() - getX(), dz = target.getZ() - getZ();
        double horizontal = Math.hypot(dx, dz);
        Direction facing = Direction.getNearest(dx, 0.0D, dz);
        BlockPos feet = blockPosition();
        BlockPos front = feet.relative(facing);
        boolean blocked = horizontalCollision || stillTicks >= 5;
        boolean above = target.getY() > getY() + 1.0D;

        if (blocked && breakCooldown <= 0) { // força bruta: destrói tudo que impede (corredor de 3 de altura)
            boolean any = false;
            for (int k = 0; k < 3; k++) {
                BlockPos p = front.above(k);
                if (breakableBlock(p)) { level().destroyBlock(p, false, this); any = true; }
            }
            if (any) { breakCooldown = 2; speedCap = 0.2D; swing(InteractionHand.MAIN_HAND); return; }
        }
        smartBreak(facing, target);
        if (!placesBlocks()) return;
        boolean far = target.getY() > getY() + 2.5D && target.getY() < getY() + 7.0D;
        if (target.getY() < getY() - 2.5D && horizontal <= 2.0D && onGround() && breakCooldown <= 0) { // alvo num buraco: cava para baixo
            BlockPos under = feet.below();
            if (breakableBlock(under)) { level().destroyBlock(under, false, this); breakCooldown = 3; swing(InteractionHand.MAIN_HAND); }
        }

        if (above && horizontal <= (far ? 2.5D : 1.5D)) { // logo embaixo do jogador: sobe em coluna, parado
            speedCap = 0.0D;
            Vec3 dm = getDeltaMovement();
            setDeltaMovement(0.0D, dm.y, 0.0D);
            BlockPos ceiling = feet.above(2);
            if (breakCooldown <= 0 && breakableBlock(ceiling)) { level().destroyBlock(ceiling, false, this); breakCooldown = 2; }
            if (onGround()) getJumpControl().jump();
            else if (placeCooldown <= 0 && getDeltaMovement().y <= 0.1D && level().getBlockState(feet.below()).canBeReplaced()) place(feet.below());
        } else if (above) { // jogador mais alto: escada, um bloco à frente e sobe nele, devagar
            speedCap = 0.35D;
            BlockPos ceiling = feet.above(2);
            if (breakCooldown <= 0 && breakableBlock(ceiling)) { level().destroyBlock(ceiling, false, this); breakCooldown = 2; }
            if (level().getBlockState(front).canBeReplaced()) {
                if (placeCooldown <= 0 && onGround()) place(front);
            } else if (onGround()) {
                getJumpControl().jump();
            }
        } else { // mesmo nível ou abaixo: ponte sobre buracos, devagar
            BlockPos floor = front.below();
            if (level().getBlockState(front).canBeReplaced() && level().getBlockState(floor).canBeReplaced()
                    && target.getY() >= getY() - 1.5D) {
                speedCap = 0.3D;
                if (placeCooldown <= 0 && onGround()) place(floor);
            }
        }
    }

    /** Quebra portas, alçapões e vidros no caminho (com drops), como o ParasitePlayer do Netherite Supremo. */
    private void smartBreak(Direction facing, LivingEntity target) {
        if (breakCooldown > 0) return;
        for (int i = 0; i <= 2; i++) {
            for (int k = 0; k < 2; k++) {
                BlockPos p = blockPosition().relative(facing, i).above(k);
                BlockState st = level().getBlockState(p);
                if (st.is(net.minecraft.tags.BlockTags.DOORS) || st.is(net.minecraft.tags.BlockTags.TRAPDOORS)
                        || st.is(net.minecraftforge.common.Tags.Blocks.GLASS) || st.is(net.minecraftforge.common.Tags.Blocks.GLASS_PANES)) {
                    level().destroyBlock(p, true, this);
                    breakCooldown = 4;
                    swing(InteractionHand.MAIN_HAND);
                    return;
                }
            }
        }
    }

    /** O Stalker coloca blocos (ponte/coluna); variantes podem desligar isso. */
    protected boolean placesBlocks() { return true; }

    private boolean breakableBlock(BlockPos p) {
        BlockState s = level().getBlockState(p);
        return !s.isAir() && s.getFluidState().isEmpty() && s.getDestroySpeed(level(), p) >= 0.0F && !own(p);
    }

    private void place(BlockPos p) {
        BlockState block = Blocks.COBBLESTONE.defaultBlockState();
        level().setBlock(p, block, 3);
        placed.put(p.immutable(), level().getGameTime());
        level().playSound(null, p, block.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
        placeCooldown = 1;
    }

    // ---- resistências ----
    @Override public boolean isInvulnerableTo(DamageSource source) {
        if (isDowned()) return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        return source.is(DamageTypeTags.IS_PROJECTILE) || super.isInvulnerableTo(source);
    }
    @Override public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect() != MobEffects.POISON && super.canBeAffected(effect);
    }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return br.codex.parasiteassistant.ModSounds.STALKER_IDLE.get(); }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) { return br.codex.parasiteassistant.ModSounds.STALKER_HIT.get(); }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return br.codex.parasiteassistant.ModSounds.STALKER_DEATH.get(); }
    @Override public int getAmbientSoundInterval() { return 240; }
    @Override public boolean canBreatheUnderwater() { return true; }
    @Override public boolean shouldDespawnInPeaceful() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }

    @Override protected void actuallyHurt(DamageSource source, float amount) { super.actuallyHurt(source, amount * 0.85F); }

    @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); tag.putBoolean("Downed", isDowned()); }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setPersistenceRequired();
        if (tag.getBoolean("Downed")) { entityData.set(DOWNED, true); setNoAi(true); }
    }
}
