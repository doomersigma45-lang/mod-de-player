package br.codex.parasiteassistant.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** O que o assistente faz enquanto descansa: plantação, cercado com animais e oferecer uma flor. */
public class RestActivities {
    private record Step(BlockPos pos, BlockState state) { }

    private final ParasitePlayerEntity mob;
    private final ArrayDeque<Step> queue = new ArrayDeque<>();
    private BlockPos farm;          // centro (água) da plantação
    private boolean farmTried;
    private BlockPos pen;           // centro do cercado
    private BlockPos penGap;
    private boolean penTried;
    private boolean penClosed;
    private int penTicks;
    private int flowerCooldown = 100;
    private int flowerShown;

    public RestActivities(ParasitePlayerEntity mob) { this.mob = mob; }

    private boolean grief(Level level) { return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING); }

    public void stop() {
        flowerShown = 0;
        if (mob.isShowingFlower()) mob.setShowingFlower(false);
    }

    public void tick() {
        Level level = mob.level();
        if (flowerShown > 0 && --flowerShown == 0) mob.setShowingFlower(false);
        if (flowerCooldown > 0) flowerCooldown--;
        if (mob.getTarget() != null) return;
        int t = mob.tickCount;

        if (t % 20 == 5 && flowerCooldown <= 0) offerFlower(level);

        if (!grief(level)) return;
        if (t % 10 == 0 && !queue.isEmpty()) {
            Step s = queue.poll();
            level.setBlock(s.pos(), s.state(), 3);
            level.playSound(null, s.pos(), s.state().getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
            mob.swing(InteractionHand.MAIN_HAND);
            return;
        }
        if (!queue.isEmpty()) return;

        if (!farmTried && t % 40 == 11) { farmTried = true; planFarm(level); return; }
        if (farm != null && t % 200 == 13) harvest(level);
        if (farmTried && !penTried && t % 40 == 21) { penTried = true; planPen(level); }
        if (pen != null && !penClosed) tickPen(level);
    }

    private boolean solidGround(Level level, BlockPos ground) {
        BlockState s = level.getBlockState(ground);
        return !s.isAir() && s.getFluidState().isEmpty() && s.isFaceSturdy(level, ground, net.minecraft.core.Direction.UP);
    }

    private boolean freeAbove(Level level, BlockPos ground) {
        BlockState a = level.getBlockState(ground.above());
        return a.canBeReplaced() && a.getFluidState().isEmpty();
    }

    // ---------- plantação 3x3 com água no meio ----------
    private void planFarm(Level level) {
        int y = mob.blockPosition().below().getY();
        BlockPos base = null;
        double best = 1e9;
        for (int dx = -7; dx <= 7; dx++) for (int dz = -7; dz <= 7; dz++) {
            if (Math.abs(dx) < 3 && Math.abs(dz) < 3) continue;
            BlockPos c = new BlockPos(mob.blockPosition().getX() + dx, y, mob.blockPosition().getZ() + dz);
            boolean ok = true;
            for (int i = -1; i <= 1 && ok; i++) for (int j = -1; j <= 1 && ok; j++) {
                BlockPos g = c.offset(i, 0, j);
                ok = level.getBlockState(g).is(BlockTags.DIRT) && freeAbove(level, g);
            }
            double d = dx * dx + dz * dz;
            if (ok && d < best) { best = d; base = c; }
        }
        if (base == null) return;
        farm = base;
        mob.sayToOwner("Enquanto descanso, vou fazer uma plantaçãozinha.");
        Block[] crops = {Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES};
        int n = 0;
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            BlockPos g = base.offset(i, 0, j);
            if (i == 0 && j == 0) { queue.add(new Step(g, Blocks.WATER.defaultBlockState())); continue; }
            queue.add(new Step(g, Blocks.FARMLAND.defaultBlockState()));
            queue.add(new Step(g.above(), crops[n++ % crops.length].defaultBlockState()));
        }
    }

    private void harvest(Level level) {
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            BlockPos p = farm.offset(i, 1, j);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof CropBlock crop && crop.isMaxAge(s)) {
                level.destroyBlock(p, true, mob);
                level.setBlock(p, crop.defaultBlockState(), 3);
                mob.swing(InteractionHand.MAIN_HAND);
                return;
            }
        }
    }

    // ---------- cercado 5x5 com um vão, fechado depois que os animais entram ----------
    private void planPen(Level level) {
        int y = mob.blockPosition().below().getY();
        BlockPos best = null;
        double bd = 1e9;
        for (int dx = -9; dx <= 9; dx++) for (int dz = -9; dz <= 9; dz++) {
            if (Math.abs(dx) < 4 && Math.abs(dz) < 4) continue;
            BlockPos c = new BlockPos(mob.blockPosition().getX() + dx, y, mob.blockPosition().getZ() + dz);
            if (farm != null && Math.abs(c.getX() - farm.getX()) < 5 && Math.abs(c.getZ() - farm.getZ()) < 5) continue;
            boolean ok = true;
            for (int i = -2; i <= 2 && ok; i++) for (int j = -2; j <= 2 && ok; j++) {
                BlockPos g = c.offset(i, 0, j);
                ok = solidGround(level, g) && freeAbove(level, g);
            }
            double d = dx * dx + dz * dz;
            if (ok && d < bd) { bd = d; best = c; }
        }
        if (best == null) return;
        pen = best;
        penGap = best.offset(2, 1, 0);
        mob.sayToOwner("Vou fazer um cercado para os animais.");
        BlockState fence = Blocks.OAK_FENCE.defaultBlockState();
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) {
            if (Math.abs(i) != 2 && Math.abs(j) != 2) continue;
            BlockPos p = best.offset(i, 1, j);
            if (p.equals(penGap)) continue;
            queue.add(new Step(p, fence));
        }
    }

    private AABB interior() {
        return new AABB(pen.getX() - 1, pen.getY() + 1, pen.getZ() - 1, pen.getX() + 2, pen.getY() + 3, pen.getZ() + 2);
    }

    private static boolean isFarmAnimal(Entity e) {
        return e instanceof Cow || e instanceof Pig || e instanceof Sheep || e instanceof Chicken;
    }

    private void tickPen(Level level) {
        penTicks++;
        if (penTicks % 40 != 0) return;
        List<Animal> inside = level.getEntitiesOfClass(Animal.class, interior(), RestActivities::isFarmAnimal);
        List<Animal> outside = new ArrayList<>(level.getEntitiesOfClass(Animal.class, mob.getBoundingBox().inflate(24.0D),
                a -> isFarmAnimal(a) && !a.getBoundingBox().intersects(interior())));
        boolean enough = inside.size() >= 3 || (!inside.isEmpty() && outside.isEmpty());
        if (enough || penTicks > 1800 || (inside.isEmpty() && outside.isEmpty() && penTicks > 200)) {
            level.setBlock(penGap, Blocks.OAK_FENCE.defaultBlockState(), 3);
            penClosed = true;
            if (!inside.isEmpty()) mob.sayToOwner("Prontinho, os bichinhos estão no cercado.");
            return;
        }
        outside.sort((a, b) -> Double.compare(a.distanceToSqr(mob), b.distanceToSqr(mob)));
        int led = 0;
        for (Animal a : outside) {
            if (led++ >= 3) break;
            if (penTicks > 600 && a.distanceToSqr(pen.getX() + 0.5D, pen.getY() + 1, pen.getZ() + 0.5D) < 400.0D) {
                a.teleportTo(pen.getX() + 0.5D, pen.getY() + 1, pen.getZ() + 0.5D);
            } else {
                a.getNavigation().moveTo(pen.getX() + 0.5D, pen.getY() + 1, pen.getZ() + 0.5D, 1.0D);
            }
        }
    }

    // ---------- flor para aldeões, vendedor ambulante e golens ----------
    private void offerFlower(Level level) {
        LivingEntity near = null;
        double best = 36.0D;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(6.0D),
                x -> x instanceof AbstractVillager || x instanceof IronGolem)) {
            double d = e.distanceToSqr(mob);
            if (d < best) { best = d; near = e; }
        }
        if (near == null) return;
        double chance = near instanceof WanderingTrader ? 0.6D : near instanceof IronGolem ? 1.0D : 0.25D;
        if (mob.getRandom().nextDouble() >= chance) { flowerCooldown = 100; return; }
        flowerCooldown = 600;
        mob.setShowingFlower(true);
        flowerShown = 80;
        mob.getLookControl().setLookAt(near, 30.0F, 30.0F);
        mob.swing(InteractionHand.MAIN_HAND);
        if (near instanceof IronGolem golem) {
            golem.offerFlower(true); // o golem mostra a flor de volta
        } else {
            level.broadcastEntityEvent(near, (byte) 12); // corações
            level.playSound(null, near.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
        mob.changeMood(1);
    }
}
