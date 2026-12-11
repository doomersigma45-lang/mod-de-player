package br.codex.parasiteassistant.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Variante do Stalker com a parte de baixo de aranha: escala paredes e prende o jogador com teias; não coloca blocos. */
public class SpiderStalkerEntity extends StalkerEntity {
    private static final EntityDataAccessor<Byte> CLIMBING = SynchedEntityData.defineId(SpiderStalkerEntity.class, EntityDataSerializers.BYTE);
    private final Map<BlockPos, Long> webs = new HashMap<>();
    private int webCooldown = 80;

    public SpiderStalkerEntity(EntityType<? extends SpiderStalkerEntity> type, Level level) { super(type, level); }

    @Override protected PathNavigation createNavigation(Level level) { return new WallClimberNavigation(this, level); }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(CLIMBING, (byte) 0);
    }

    @Override public boolean onClimbable() { return (entityData.get(CLIMBING) & 1) != 0; }

    @Override protected boolean placesBlocks() { return false; }

    /** Teias não prendem a aranha. */
    @Override public void makeStuckInBlock(BlockState state, Vec3 motion) {
        if (!state.is(Blocks.COBWEB)) super.makeStuckInBlock(state, motion);
    }

    @Override public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect() != MobEffects.POISON && super.canBeAffected(effect);
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide || !(level() instanceof ServerLevel server)) return;
        byte flags = entityData.get(CLIMBING);
        entityData.set(CLIMBING, horizontalCollision ? (byte) (flags | 1) : (byte) (flags & ~1));

        long now = server.getGameTime();
        webs.entrySet().removeIf(e -> {
            if (now - e.getValue() < 300L) return false;
            if (server.getBlockState(e.getKey()).is(Blocks.COBWEB)) server.setBlock(e.getKey(), Blocks.AIR.defaultBlockState(), 3);
            return true;
        });

        if (webCooldown > 0) webCooldown--;
        LivingEntity target = getTarget();
        if (target == null || webCooldown > 0) return;
        double dist = distanceTo(target);
        if (dist < 3.0D || dist > 22.0D || !getSensing().hasLineOfSight(target)) return;
        shootWeb(server, target);
        webCooldown = 160;
    }

    /** Solta teia no jogador: teias no lugar dele e lentidão (a lentidão vale mesmo sem mobGriefing). */
    private void shootWeb(ServerLevel server, LivingEntity target) {
        Vec3 from = getEyePosition();
        Vec3 to = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        Vec3 step = to.subtract(from).scale(1.0D / 12.0D);
        ItemParticleOption string = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.STRING));
        for (int i = 1; i <= 12; i++) {
            Vec3 p = from.add(step.scale(i));
            server.sendParticles(string, p.x, p.y, p.z, 2, 0.05D, 0.05D, 0.05D, 0.02D);
        }
        playSound(SoundEvents.SPIDER_AMBIENT, 1.4F, 0.6F);
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
        if (!server.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        long now = server.getGameTime();
        for (BlockPos p : new BlockPos[]{target.blockPosition(), target.blockPosition().above()}) {
            BlockState s = server.getBlockState(p);
            if (s.canBeReplaced() && s.getFluidState().isEmpty()) {
                server.setBlock(p, Blocks.COBWEB.defaultBlockState(), 3);
                webs.put(p.immutable(), now);
            }
        }
    }
}
