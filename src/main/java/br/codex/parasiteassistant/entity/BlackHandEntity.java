package br.codex.parasiteassistant.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Mão preta que sai da água negra, agarra o jogador e o puxa para o líquido. */
public class BlackHandEntity extends Entity {
    public static final int LIFE = 72;

    public BlackHandEntity(EntityType<? extends BlackHandEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override protected void defineSynchedData() { }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }
    @Override public boolean isPickable() { return false; }
    @Override public boolean hurt(DamageSource source, float amount) { return false; }
    @Override public boolean isInvulnerable() { return true; }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (tickCount > LIFE) { discard(); return; }
        if (tickCount < 15 || tickCount > 62) return;
        Player p = level().getNearestPlayer(this, 6.0D);
        if (p == null || p.isCreative() || p.isSpectator()) return;
        Vec3 to = position().add(0.0D, 0.3D, 0.0D).subtract(p.position());
        double d = to.length();
        if (d > 0.8D) {
            Vec3 m = to.normalize().scale(0.35D);
            p.setDeltaMovement(m.x, m.y * 0.8D + 0.05D, m.z);
            p.hurtMarked = true;
            p.fallDistance = 0.0F;
        }
        if (d < 2.2D && tickCount % 10 == 0) p.hurt(damageSources().magic(), 2.0F);
    }
}
