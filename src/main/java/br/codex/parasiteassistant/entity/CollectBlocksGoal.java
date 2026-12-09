package br.codex.parasiteassistant.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

/** Procura minérios ou troncos perto do dono, vai até eles e quebra o bloco guardando os itens. */
public class CollectBlocksGoal extends Goal {
    private static final double OWNER_RADIUS_SQR = 28.0D * 28.0D;

    private final ParasitePlayerEntity mob;
    private final Set<Long> ignored = new HashSet<>();
    private BlockPos target;
    private int lastMode;
    private int mineTicks;
    private int mineNeeded;
    private int repath;
    private int stuckTicks;
    private int searchCooldown;
    private int failedSearches;
    private double bestDist;

    public CollectBlocksGoal(ParasitePlayerEntity mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean matches(BlockState state) {
        return switch (mob.getCollectMode()) {
            case ParasitePlayerEntity.COLLECT_ORES -> state.is(Tags.Blocks.ORES);
            case ParasitePlayerEntity.COLLECT_WOOD -> state.is(BlockTags.LOGS);
            default -> false;
        };
    }

    private boolean active() {
        return mob.getCollectMode() != ParasitePlayerEntity.COLLECT_NONE && !mob.isTerrorMode()
                && !mob.isOrderedToSit() && mob.getOwner() != null && !mob.isDeliverPending();
    }

    @Override public boolean canUse() {
        if (mob.level().isClientSide || !active()) return false;
        if (mob.getCollectMode() != lastMode) { lastMode = mob.getCollectMode(); ignored.clear(); failedSearches = 0; }
        if (searchCooldown > 0) { searchCooldown--; return false; }
        target = findTarget();
        if (target == null) {
            searchCooldown = 40;
            if (++failedSearches >= 4) {
                failedSearches = 0;
                ignored.clear();
                mob.stopCollecting("Não encontrei mais nada para coletar por perto.");
            }
            return false;
        }
        failedSearches = 0;
        return true;
    }

    @Override public boolean canContinueToUse() {
        return target != null && active() && matches(mob.level().getBlockState(target));
    }

    @Override public void start() {
        mineTicks = 0;
        repath = 0;
        stuckTicks = 0;
        bestDist = Double.MAX_VALUE;
        float hardness = mob.level().getBlockState(target).getDestroySpeed(mob.level(), target);
        mineNeeded = (int) Mth.clamp(hardness * 8.0F, 10.0F, 60.0F);
    }

    @Override public void stop() {
        mob.getNavigation().stop();
        target = null;
    }

    @Override public void tick() {
        if (target == null) return;
        Vec3 center = Vec3.atCenterOf(target);
        mob.getLookControl().setLookAt(center.x, center.y, center.z);
        double dist = mob.getEyePosition().distanceTo(center);
        double reach = mob.getCollectMode() == ParasitePlayerEntity.COLLECT_WOOD ? 6.0D : 4.5D;
        if (dist <= reach) {
            mob.getNavigation().stop();
            if (++mineTicks % 6 == 0) mob.swing(InteractionHand.MAIN_HAND);
            if (mineTicks >= mineNeeded) {
                mob.breakAndCollect(target);
                target = null;
            }
        } else {
            if (--repath <= 0) {
                repath = 10;
                mob.getNavigation().moveTo(center.x, target.getY(), center.z, 1.1D);
            }
            if (dist < bestDist - 0.25D) {
                bestDist = dist;
                stuckTicks = 0;
            } else if (++stuckTicks > 80) {
                ignored.add(target.asLong());
                target = null;
            }
        }
    }

    private BlockPos findTarget() {
        Level level = mob.level();
        BlockPos origin = mob.blockPosition();
        Vec3 owner = mob.getOwner().position();
        int radius = 14;
        int up = mob.getCollectMode() == ParasitePlayerEntity.COLLECT_WOOD ? 10 : 6;
        int down = 6;
        BlockPos best = null;
        double bestCost = Double.MAX_VALUE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
            for (int dy = -down; dy <= up; dy++) {
                pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                if (!level.hasChunkAt(pos) || ignored.contains(pos.asLong())) continue;
                if (!matches(level.getBlockState(pos))) continue;
                if (Vec3.atCenterOf(pos).distanceToSqr(owner) > OWNER_RADIUS_SQR) continue;
                double cost = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (mob.getCollectMode() == ParasitePlayerEntity.COLLECT_WOOD) cost += Math.max(0, dy) * 1.5D;
                else if (!exposed(level, pos)) cost += 5.0D;
                if (cost < bestCost) { bestCost = cost; best = pos.immutable(); }
            }
        }
        return best;
    }

    private static boolean exposed(Level level, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            if (!level.getBlockState(pos.relative(dir)).canOcclude()) return true;
        }
        return false;
    }
}
