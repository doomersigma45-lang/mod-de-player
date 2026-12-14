package br.codex.parasiteassistant.entity.dream;

import br.codex.parasiteassistant.DistortedEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Herobrine: invencível, atravessa paredes, solta raios, tira mobs/jogador do mundo e rouba os itens do jogador. */
public class HerobrineEntity extends DreamMob {
    private int cooldown = 200, strike;
    private boolean charging;

    public HerobrineEntity(EntityType<? extends HerobrineEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 1500.0D).add(Attributes.ATTACK_DAMAGE, 150.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D).add(Attributes.FOLLOW_RANGE, 80.0D).add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override public void tick() {
        this.noPhysics = true;
        super.tick();
        setNoGravity(true);
    }

    /** Invencível: só comandos (/kill) e o vazio o afetam. */
    @Override public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        return false;
    }

    @Override public boolean canBeAffected(MobEffectInstance effect) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void pushEntities() { }
    @Override public boolean isOnFire() { return false; }
    @Override protected SoundEvent getAmbientSound() { return null; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return null; }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel level)) return;
        Player t = nearestPlayer(80.0D);
        if (t == null) { setDeltaMovement(getDeltaMovement().scale(0.8D)); return; }
        setTarget(t);
        getLookControl().setLookAt(t, 60.0F, 60.0F);
        if (cooldown > 0) cooldown--;
        if (strike > 0) strike--;
        Vec3 goal = t.position().add(0.0D, 0.0D, 0.0D);
        Vec3 to = goal.subtract(position());
        double d = to.length();
        double want = charging ? 1.5D : 9.0D;
        if (d > want + 1.0D) setDeltaMovement(getDeltaMovement().scale(0.6D).add(to.scale(1.0D / d).scale(charging ? 0.45D : 0.3D)));
        else if (d < want - 2.0D) setDeltaMovement(getDeltaMovement().scale(0.6D).add(to.scale(-1.0D / Math.max(d, 0.1D)).scale(0.2D)));
        else setDeltaMovement(getDeltaMovement().scale(0.6D));
        move(MoverType.SELF, getDeltaMovement());
        if (charging && d <= 2.8D && strike == 0) {
            doHurtTarget(t);
            strike = 40;
            charging = false;
            cooldown = 80;
        }
        if (cooldown > 0 || charging || d > 40.0D) return;
        cooldown = 80 + random.nextInt(120);
        int roll = random.nextInt(100);
        if (roll < 40) { // raio
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) { bolt.moveTo(t.getX(), t.getY(), t.getZ()); level.addFreshEntity(bolt); }
        } else if (roll < 60) { // tira os mobs do mundo
            for (Mob m : level.getEntitiesOfClass(Mob.class, t.getBoundingBox().inflate(28.0D), m -> !(m instanceof DreamMob))) {
                level.sendParticles(ParticleTypes.SMOKE, m.getX(), m.getY() + 1, m.getZ(), 20, 0.3, 0.6, 0.3, 0.02);
                m.discard();
            }
        } else if (roll < 72) { // rouba os itens (caem espalhados pelo chão, sem sumir)
            for (int i = 0; i < t.getInventory().getContainerSize(); i++) {
                ItemStack s = t.getInventory().getItem(i);
                if (s.isEmpty()) continue;
                t.getInventory().setItem(i, ItemStack.EMPTY);
                ItemEntity ie = new ItemEntity(level, t.getX() + (random.nextDouble() - 0.5D) * 16.0D, t.getY() + 1.0D,
                        t.getZ() + (random.nextDouble() - 0.5D) * 16.0D, s);
                ie.setUnlimitedLifetime();
                level.addFreshEntity(ie);
            }
            t.sendSystemMessage(Component.literal("<Herobrine> ...").withStyle(net.minecraft.ChatFormatting.WHITE));
        } else if (roll < 82) { // tira o jogador do mundo (de volta para o overworld)
            if (t instanceof ServerPlayer sp) DistortedEvents.leave(sp);
        } else charging = true; // investida corpo a corpo
    }
}
