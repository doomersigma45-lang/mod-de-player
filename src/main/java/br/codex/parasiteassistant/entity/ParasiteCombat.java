package br.codex.parasiteassistant.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Habilidades de combate: laser, puxar o oponente, colocar blocos e quebrar blocos. */
public class ParasiteCombat {
    public static final float LASER_DAMAGE = 10.0F;
    private static final int LASER_TICKS = 50;

    private final ParasitePlayerEntity mob;
    private int laserTicks;
    private int laserCooldown = 60;
    private int pullCooldown = 40;
    private int placeCooldown;
    private int breakCooldown;
    private int stillTicks;
    private boolean laserActive;
    private Vec3 last;

    public ParasiteCombat(ParasitePlayerEntity mob) { this.mob = mob; }

    public void tick() {
        if (laserCooldown > 0) laserCooldown--;
        if (pullCooldown > 0) pullCooldown--;
        if (placeCooldown > 0) placeCooldown--;
        if (breakCooldown > 0) breakCooldown--;
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive()) {
            endLaser();
            stillTicks = 0;
            return;
        }
        double dist = mob.distanceTo(target);
        boolean see = mob.getSensing().hasLineOfSight(target);
        laser(target, dist, see);
        pull(target, dist, see);
        terrain(target, dist, see);
    }

    private void laser(LivingEntity target, double dist, boolean see) {
        if (laserActive) {
            mob.getLookControl().setLookAt(target, 60.0F, 60.0F);
            if (!see || dist > 30.0D || --laserTicks <= 0) { endLaser(); return; }
            if (laserTicks % 5 == 0 && laserTicks <= LASER_TICKS - 10) {
                target.hurt(mob.damageSources().indirectMagic(mob, mob), LASER_DAMAGE);
            }
        } else if (laserCooldown <= 0 && see && dist >= 3.0D && dist <= 28.0D) {
            laserActive = true;
            laserTicks = LASER_TICKS;
            mob.setLaserTarget(target.getId());
            mob.playSound(SoundEvents.BEACON_ACTIVATE, 1.5F, 1.0F);
        }
    }

    private void endLaser() {
        if (!laserActive) return;
        laserActive = false;
        laserCooldown = 200;
        mob.setLaserTarget(-1);
        mob.playSound(SoundEvents.BEACON_DEACTIVATE, 1.0F, 1.0F);
    }

    /** Puxa o oponente distante para perto dele. */
    private void pull(LivingEntity target, double dist, boolean see) {
        if (laserActive || pullCooldown > 0 || !see || dist < 6.0D || dist > 24.0D) return;
        Vec3 toMob = mob.position().subtract(target.position());
        Vec3 horizontal = new Vec3(toMob.x, 0.0D, toMob.z);
        if (horizontal.lengthSqr() < 1.0E-4D) return;
        target.setDeltaMovement(horizontal.normalize().scale(1.5D).add(0.0D, 0.35D, 0.0D));
        target.hurtMarked = true;
        pullCooldown = 100;
        mob.playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 1.2F, 0.8F);
    }

    /** Quebra paredes e coloca blocos (ponte/escada) quando está preso tentando alcançar o alvo. */
    private void terrain(LivingEntity target, double dist, boolean see) {
        Vec3 pos = mob.position();
        if (last != null && Math.hypot(pos.x - last.x, pos.z - last.z) < 0.05D) stillTicks++; else stillTicks = 0;
        last = pos;
        if (stillTicks < 10 || dist <= 2.5D) return;
        Level level = mob.level();
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        if (see && !mob.getBowStack().isEmpty()) return;

        Direction facing = Direction.getNearest(target.getX() - mob.getX(), 0.0D, target.getZ() - mob.getZ());
        BlockPos feet = mob.blockPosition();
        BlockPos front = feet.relative(facing);
        boolean targetAbove = target.getY() > mob.getY() + 1.5D;

        if (breakCooldown <= 0) {
            BlockPos[] candidates = {front, front.above(), feet.above(2)};
            for (int i = 0; i < candidates.length; i++) {
                if (i == 2 && !targetAbove) continue;
                if (breakable(level, candidates[i])) {
                    level.destroyBlock(candidates[i], true, mob);
                    breakCooldown = 10;
                    return;
                }
            }
        }
        if (placeCooldown > 0) return;
        if (!targetAbove) {
            BlockPos floor = front.below();
            if (mob.onGround() && level.getBlockState(floor).canBeReplaced()) place(level, floor);
        } else if (mob.onGround()) {
            mob.getJumpControl().jump();
        } else if (mob.getDeltaMovement().y <= 0.1D && level.getBlockState(feet.below()).canBeReplaced()) {
            place(level, feet.below());
        }
    }

    private void place(Level level, BlockPos pos) {
        BlockState block = Blocks.COBBLESTONE.defaultBlockState();
        level.setBlock(pos, block, 3);
        level.playSound(null, pos, block.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
        placeCooldown = 8;
    }

    private static boolean breakable(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && state.getDestroySpeed(level, pos) >= 0.0F && state.getFluidState().isEmpty()
                && !state.is(BlockTags.DOORS) && level.getBlockEntity(pos) == null;
    }
}
