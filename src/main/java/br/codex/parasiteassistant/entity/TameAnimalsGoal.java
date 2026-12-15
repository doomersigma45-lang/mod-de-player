package br.codex.parasiteassistant.entity;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Donkey;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Mule;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/** Vai até lobos, gatos e cavalos selvagens e os domestica para si mesmo (marcados como "do assistente"). */
public class TameAnimalsGoal extends Goal {
    public static final String TAMED_BY_ASSISTANT = "parasiteassistant_tamed_by_assistant";
    /** UUID do jogador dono do assistente que domesticou o animal (sobrevive se o assistente morrer e voltar). */
    public static final String TAMER = "parasiteassistant_tamer";

    private final ParasitePlayerEntity mob;
    private Mob target;
    private int ticks, searchCooldown, failedSearches, repath, lifetime;
    private final java.util.Set<java.util.UUID> skipped = new java.util.HashSet<>();

    public TameAnimalsGoal(ParasitePlayerEntity mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean active() {
        return mob.wantsToTame() && !mob.isTerrorMode() && !mob.isOrderedToSit() && mob.getOwner() instanceof Player && !mob.isDeliverPending();
    }

    private static boolean wild(Mob m) {
        if (!m.isAlive()) return false;
        if (m instanceof Wolf || m instanceof Cat) return !((TamableAnimal) m).isTame();
        if (m instanceof Horse || m instanceof Donkey || m instanceof Mule) return !((AbstractHorse) m).isTamed();
        return false;
    }

    @Override public boolean canUse() {
        if (mob.level().isClientSide || !active()) return false;
        if (searchCooldown > 0) { searchCooldown--; return false; }
        List<Mob> found = mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(28.0D), TameAnimalsGoal::wild);
        found.removeIf(m -> m.distanceToSqr(mob.getOwner()) > 40.0D * 40.0D || skipped.contains(m.getUUID()));
        target = found.stream().min(Comparator.comparingDouble(m -> m.distanceToSqr(mob))).orElse(null);
        if (target == null) {
            searchCooldown = 40;
            if (++failedSearches >= 4) {
                failedSearches = 0;
                if (mob.isAutoTame()) mob.endAutoTame();
                else mob.stopCollecting("Não há mais animais selvagens para domesticar por perto.");
            }
            return false;
        }
        failedSearches = 0;
        return true;
    }

    @Override public boolean canContinueToUse() { return target != null && target.isAlive() && wild(target) && active(); }

    @Override public void start() { ticks = 0; repath = 0; lifetime = 0; }

    @Override public void stop() { mob.getNavigation().stop(); target = null; }

    @Override public void tick() {
        if (target == null) return;
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (++lifetime > 900) { skipped.add(target.getUUID()); target = null; return; } // não alcança: desiste deste
        if (mob.distanceToSqr(target) > 2.6D * 2.6D) {
            ticks = 0;
            if (--repath <= 0) { repath = 10; mob.getNavigation().moveTo(target, 1.1D); }
            return;
        }
        mob.getNavigation().stop();
        target.getNavigation().stop();
        if (++ticks % 8 == 0) mob.swing(InteractionHand.MAIN_HAND);
        if (ticks >= 60 && mob.getOwner() instanceof Player owner) {
            if (target instanceof TamableAnimal t) {
                t.setTame(true);
                t.setOwnerUUID(mob.getUUID()); // o animal é do assistente, não do jogador
                t.setTarget(null);
            } else if (target instanceof AbstractHorse h) {
                h.setTamed(true);
                h.setOwnerUUID(mob.getUUID());
            }
            target.getPersistentData().putBoolean(TAMED_BY_ASSISTANT, true);
            target.getPersistentData().putString(TAMER, owner.getUUID().toString());
            mob.level().broadcastEntityEvent(target, (byte) 7); // corações
            mob.sayToOwner("Domestiquei " + (target instanceof Wolf ? "um lobo" : target instanceof Cat ? "um gato" : "um cavalo") + ". Ele é meu!");
            int n = mob.noteTamed();
            mob.award("tame", "Melhor amigo");
            if (n >= 3) mob.award("pack", "Líder da matilha");
            target = null;
        }
    }
}
