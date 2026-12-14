package br.codex.parasiteassistant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Comportamentos extras dos mobs corrompidos: escalam, quebram blocos e esqueletos montados com flechas teleguiadas. */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID)
public class CorruptedMobs {
    private static final String ARROW_TAG = "parasiteassistant_homing";
    private static final String MOUNT_TAG = "parasiteassistant_mounted";
    private static final List<AbstractArrow> ARROWS = new ArrayList<>();

    /** Chamado quando um mob entra no mundo já corrompido. */
    static void onCorrupted(Mob mob, ServerLevel level) {
        if (!(mob instanceof Skeleton || mob instanceof Stray) || mob.getPersistentData().getBoolean(MOUNT_TAG)) return;
        mob.getPersistentData().putBoolean(MOUNT_TAG, true);
        level.getServer().execute(() -> {
            if (mob.isRemoved() || mob.isPassenger() || !level.isLoaded(mob.blockPosition())) return;
            Mob mount = level.random.nextBoolean() ? EntityType.SKELETON_HORSE.create(level) : EntityType.SPIDER.create(level);
            if (mount == null) return;
            if (mount instanceof SkeletonHorse horse) horse.setTamed(true);
            CorruptionEvents.AGGRESSIVE.add(mount); // a montaria não ganha ataque próprio
            mount.moveTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), 0.0F);
            level.addFreshEntity(mount);
            mob.startRiding(mount, true);
        });
    }

    @SubscribeEvent public static void arrowJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof AbstractArrow arrow)) return;
        if (arrow.getOwner() instanceof Mob owner && (owner instanceof Skeleton || owner instanceof Stray)
                && CorruptionEvents.AGGRESSIVE.contains(owner)) {
            arrow.getPersistentData().putBoolean(ARROW_TAG, true);
            arrow.setNoGravity(true);
            ARROWS.add(arrow);
        }
    }

    @SubscribeEvent public static void homing(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Iterator<AbstractArrow> it = ARROWS.iterator();
        while (it.hasNext()) {
            AbstractArrow a = it.next();
            if (a.isRemoved() || a.tickCount > 200 || (a.tickCount > 3 && a.getDeltaMovement().lengthSqr() < 0.01D)) { it.remove(); continue; }
            Player p = a.level().getNearestPlayer(a, 48.0D);
            if (p == null || p.isCreative() || p.isSpectator()) continue;
            Vec3 old = a.getDeltaMovement();
            double speed = Math.max(2.6D, old.length());
            Vec3 want = p.getEyePosition().subtract(a.position()).normalize();
            Vec3 dir = old.normalize().scale(0.5D).add(want.scale(0.5D)).normalize();
            a.setDeltaMovement(dir.scale(speed));
            a.hasImpulse = true;
        }
    }

    /** Flechas desses esqueletos sempre causam 15 de dano (antes da armadura). */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void arrowDamage(LivingHurtEvent event) {
        if (event.getSource().getDirectEntity() instanceof AbstractArrow a && a.getPersistentData().getBoolean(ARROW_TAG)) {
            event.setAmount(15.0F);
        }
    }

    /** Esqueletos ficam mais raros: 3 em cada 4 surgimentos naturais são cancelados. */
    @SubscribeEvent public static void rareSkeletons(net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn event) {
        Mob mob = event.getEntity();
        if (!(mob instanceof Skeleton || mob instanceof Stray)) return;
        net.minecraft.world.entity.MobSpawnType type = event.getSpawnType();
        if (type != net.minecraft.world.entity.MobSpawnType.NATURAL && type != net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION) return;
        if (event.getLevel().getRandom().nextInt(4) != 0) event.setSpawnCancelled(true);
    }

    /** Conquista "Bullseye": morrer para um esqueleto corrompido. */
    @SubscribeEvent public static void bullseye(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)) return;
        net.minecraft.world.entity.Entity killer = event.getSource().getEntity();
        if (killer instanceof Mob m && (m instanceof Skeleton || m instanceof Stray) && CorruptionEvents.AGGRESSIVE.contains(m)) {
            net.minecraft.advancements.Advancement adv = player.getServer().getAdvancements()
                    .getAdvancement(new net.minecraft.resources.ResourceLocation(ParasiteAssistant.MODID, "bullseye"));
            if (adv != null) player.getAdvancements().award(adv, "killed");
        }
    }

    private static boolean ally(net.minecraft.world.entity.Entity e) {
        return e instanceof br.codex.parasiteassistant.entity.StalkerEntity || (e instanceof Mob m && CorruptionEvents.AGGRESSIVE.contains(m));
    }

    /** Corrompidos e stalkers só têm o jogador como alvo (nada de atacar golem, aldeão ou uns aos outros). */
    @SubscribeEvent public static void changeTarget(net.minecraftforge.event.entity.living.LivingChangeTargetEvent event) {
        LivingEntity next = event.getNewTarget();
        if (next != null && !(next instanceof Player) && ally(event.getEntity())) event.setCanceled(true);
    }

    /** Sem fogo amigo entre corrompidos e stalkers (golpes, flechas, explosões). */
    @SubscribeEvent public static void noFriendlyFire(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        net.minecraft.world.entity.Entity attacker = event.getSource().getEntity();
        if (attacker != null && attacker != event.getEntity() && ally(attacker) && ally(event.getEntity())) event.setCanceled(true);
    }

    /** Eles se ajudam: uma única varredura por jogador a cada 2 segundos; se um aliado por perto já caça o jogador, os outros também. */
    @SubscribeEvent public static void callHelp(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 40 != 7) return;
        for (net.minecraft.server.level.ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (player.isSpectator() || !player.isAlive() || player.level().dimension() != net.minecraft.world.level.Level.OVERWORLD) continue;
            List<Mob> allies = player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48.0D), CorruptedMobs::ally);
            boolean hunted = false;
            for (Mob m : allies) if (m.getTarget() instanceof Player) { hunted = true; break; }
            if (!hunted) continue;
            for (Mob m : allies) if (m.getTarget() == null) m.setTarget(player);
        }
    }

    @SubscribeEvent public static void tick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)) return;
        if (mob.isPassenger() || !CorruptionEvents.AGGRESSIVE.contains(mob)) return;
        LivingEntity t = mob.getTarget();
        if (t == null || !t.isAlive() || !(mob.getNavigation() instanceof GroundPathNavigation)) return;
        double d2 = mob.distanceToSqr(t);
        if (d2 > 1024.0D) return;

        // escalar paredes
        if (mob.horizontalCollision && !mob.isInWater()) {
            Vec3 dm = mob.getDeltaMovement();
            if (dm.y < 0.2D) mob.setDeltaMovement(dm.x, 0.2D, dm.z);
            mob.fallDistance = 0.0F;
        }
        boolean stuck = mob.getNavigation().isDone() && d2 > 9.0D;
        if (stuck && mob.tickCount % 10 == 0) mob.getMoveControl().setWantedPosition(t.getX(), t.getY(), t.getZ(), 1.2D);

        // quebrar blocos no caminho
        if (mob.tickCount % 15 == 0 && mob.horizontalCollision && d2 > 4.0D && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            Direction dir = Direction.getNearest(t.getX() - mob.getX(), 0.0D, t.getZ() - mob.getZ());
            BlockPos feet = mob.blockPosition();
            BlockPos front = feet.relative(dir);
            List<BlockPos> cand = new ArrayList<>();
            cand.add(front);
            cand.add(front.above());
            for (BlockPos p : cand) {
                BlockState st = level.getBlockState(p);
                float hardness = st.getDestroySpeed(level, p);
                if (!st.isAir() && st.getFluidState().isEmpty() && hardness >= 0.0F && hardness < 50.0F) {
                    level.destroyBlock(p, false, mob);
                    break;
                }
            }
        }
    }

    private CorruptedMobs() { }
}
