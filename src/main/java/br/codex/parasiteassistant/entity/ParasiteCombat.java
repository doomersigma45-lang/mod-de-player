package br.codex.parasiteassistant.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Habilidades de combate: agarrar e golpear, puxar o oponente, colocar blocos e quebrar blocos. */
public class ParasiteCombat {
    /** Dano de cada golpe do agarrão (dano mágico: ignora armadura). */
    public static final float GRAB_HIT_DAMAGE = 10.0F;
    private static final int GRAB_TICKS = 36;
    private static final int GRAB_INTERVAL = 6;

    private final ParasitePlayerEntity mob;
    private int grabTicks;
    private int grabCooldown = 60;
    private int pullCooldown = 40;
    private int placeCooldown;
    private int breakCooldown;
    private int tntCooldown;
    private int stillTicks;
    private boolean grabbing;
    private Vec3 last;
    /** Blocos que ele mesmo colocou (posição -> tick): não quebra de volta por um tempo. */
    private final java.util.Map<BlockPos, Long> placed = new java.util.HashMap<>();

    public ParasiteCombat(ParasitePlayerEntity mob) { this.mob = mob; }

    public void tick() {
        if (grabCooldown > 0) grabCooldown--;
        if (pullCooldown > 0) pullCooldown--;
        if (placeCooldown > 0) placeCooldown--;
        if (breakCooldown > 0) breakCooldown--;
        if (tntCooldown > 0) tntCooldown--;
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive()) {
            endGrab();
            stillTicks = 0;
            return;
        }
        double dist = mob.distanceTo(target);
        boolean see = mob.getSensing().hasLineOfSight(target);
        grab(target, dist, see);
        pull(target, dist, see);
        terrain(target, dist, see);
    }

    /** Agarra o oponente, segura na frente dele e acerta vários golpes que ignoram armadura. */
    private void grab(LivingEntity target, double dist, boolean see) {
        if (grabbing) {
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(target, 60.0F, 60.0F);
            if (dist > 5.0D || --grabTicks <= 0) { endGrab(); return; }
            Vec3 look = mob.getLookAngle();
            Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
            if (horizontal.lengthSqr() > 1.0E-4D) horizontal = horizontal.normalize();
            Vec3 hold = mob.position().add(horizontal.scale(1.3D));
            Vec3 delta = hold.subtract(target.position());
            target.setDeltaMovement(delta.x * 0.5D, 0.0D, delta.z * 0.5D);
            target.hurtMarked = true;
            if (grabTicks % GRAB_INTERVAL == 0) {
                target.invulnerableTime = 0; // cada golpe conta inteiro
                target.hurt(mob.damageSources().indirectMagic(mob, mob), GRAB_HIT_DAMAGE);
                mob.swing(InteractionHand.MAIN_HAND);
                mob.playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1.2F, 0.8F);
            }
        } else if (grabCooldown <= 0 && see && dist <= 3.5D) {
            grabbing = true;
            grabTicks = GRAB_TICKS;
            mob.playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.2F, 0.7F);
        }
    }

    private void endGrab() {
        if (!grabbing) return;
        grabbing = false;
        grabCooldown = 160;
    }

    /** Puxa o oponente distante para perto dele. */
    private void pull(LivingEntity target, double dist, boolean see) {
        if (grabbing || pullCooldown > 0 || !see || dist < 6.0D || dist > 24.0D) return;
        Vec3 toMob = mob.position().subtract(target.position());
        Vec3 horizontal = new Vec3(toMob.x, 0.0D, toMob.z);
        if (horizontal.lengthSqr() < 1.0E-4D) return;
        target.setDeltaMovement(horizontal.normalize().scale(1.5D).add(0.0D, 0.35D, 0.0D));
        target.hurtMarked = true;
        pullCooldown = 100;
        mob.playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 1.2F, 0.8F);
    }

    /** Quebra paredes e coloca blocos (ponte, escada e coluna) para alcançar o alvo. */
    private void terrain(LivingEntity target, double dist, boolean see) {
        Vec3 pos = mob.position();
        if (last != null && Math.hypot(pos.x - last.x, pos.z - last.z) < 0.05D) stillTicks++; else stillTicks = 0;
        last = pos;
        if (grabbing || dist <= 2.5D) return;
        Level level = mob.level();
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        if (see && !mob.getBowStack().isEmpty()) return; // com arco e alvo à vista, ele atira em vez de construir

        double dx = target.getX() - mob.getX();
        double dz = target.getZ() - mob.getZ();
        double horizontal = Math.hypot(dx, dz);
        boolean targetAbove = target.getY() > mob.getY() + 1.0D;
        // preso = parado ou sem caminho; a coluna não espera isso porque o pathfinding fica andando em volta da torre
        boolean blocked = stillTicks >= 5 || mob.getNavigation().isDone();
        boolean pillar = targetAbove && horizontal <= 6.0D;
        if (!pillar && !blocked) return;

        Direction facing = Direction.getNearest(dx, 0.0D, dz);
        BlockPos feet = mob.blockPosition();
        BlockPos front = feet.relative(facing);

        // TNT: só quando uma parede grossa (ou que não cede) impede de chegar no oponente
        if (tntCooldown <= 0 && blocked && ((!isOwnBlock(level, front) && breakable(level, front)) || (!isOwnBlock(level, front.above()) && breakable(level, front.above())))) {
            BlockPos behind = front.relative(facing);
            boolean thick = breakable(level, behind) || breakable(level, behind.above());
            if (((thick && stillTicks >= 30) || stillTicks >= 80) && throwTnt(level, target, facing, front)) {
                tntCooldown = 400;
                return;
            }
        }
        if (breakCooldown <= 0) {
            BlockPos[] candidates = {front, front.above(), feet.above(2)};
            for (int i = 0; i < candidates.length; i++) {
                if (i == 2 ? !targetAbove : !blocked) continue;
                if (!isOwnBlock(level, candidates[i]) && breakable(level, candidates[i])) {
                    level.destroyBlock(candidates[i], true, mob);
                    breakCooldown = 10;
                    return;
                }
            }
        }
        if (placeCooldown > 0) return;

        if (pillar) { // alvo em cima e perto: pula e põe um bloco embaixo de si
            if (mob.onGround()) mob.getJumpControl().jump();
            else if (mob.getDeltaMovement().y <= 0.1D && level.getBlockState(feet.below()).canBeReplaced()) place(level, feet.below());
        } else if (targetAbove) { // alvo em cima e longe: faz uma escada de blocos
            if (mob.onGround() && level.getBlockState(front).canBeReplaced() && level.getBlockState(front.above()).canBeReplaced()) {
                place(level, front);
                mob.getJumpControl().jump();
            }
        } else { // mesmo nível ou abaixo: ponte sobre o buraco
            BlockPos floor = front.below();
            if (mob.onGround() && level.getBlockState(front).canBeReplaced() && level.getBlockState(floor).canBeReplaced()) {
                place(level, floor);
            }
        }
    }

    /** Joga uma TNT na parede (não joga se o dono estiver perto da explosão). */
    private boolean throwTnt(Level level, LivingEntity target, Direction facing, BlockPos wall) {
        LivingEntity owner = mob.getOwner();
        if (owner != null && owner != target && owner.distanceToSqr(wall.getX() + 0.5D, wall.getY(), wall.getZ() + 0.5D) < 36.0D) return false;
        PrimedTnt tnt = new PrimedTnt(level, mob.getX() + facing.getStepX() * 0.6D, mob.getY() + 1.0D,
                mob.getZ() + facing.getStepZ() * 0.6D, mob);
        tnt.setFuse(40);
        tnt.setDeltaMovement(facing.getStepX() * 0.5D, 0.25D, facing.getStepZ() * 0.5D);
        level.addFreshEntity(tnt);
        level.playSound(null, mob.blockPosition(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
        mob.swing(InteractionHand.MAIN_HAND);
        return true;
    }

    private void place(Level level, BlockPos pos) {
        BlockState block = Blocks.COBBLESTONE.defaultBlockState();
        level.setBlock(pos, block, 3);
        placed.put(pos.immutable(), level.getGameTime());
        level.playSound(null, pos, block.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
        placeCooldown = 8;
    }

    private boolean isOwnBlock(Level level, BlockPos pos) {
        long now = level.getGameTime();
        placed.values().removeIf(t -> now - t > 1200L);
        return placed.containsKey(pos);
    }

    private static boolean breakable(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && state.getDestroySpeed(level, pos) >= 0.0F && state.getFluidState().isEmpty()
                && !state.is(BlockTags.DOORS) && level.getBlockEntity(pos) == null;
    }
}
