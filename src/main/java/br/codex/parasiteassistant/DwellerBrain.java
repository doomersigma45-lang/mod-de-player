package br.codex.parasiteassistant;

import br.codex.parasiteassistant.entity.StalkerEntity;
import br.codex.parasiteassistant.entity.dream.DreamMob;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * "Cérebro" dos dwellers (Stalker, Spider Stalker e mobs únicos dos sonhos) e sustos do modo terror:
 * alerta em bando, punição para quem fica parado, apagar tochas, pavor crescente e sustos aleatórios.
 */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID)
public final class DwellerBrain {
    private static final Map<UUID, Vec3> ANCHOR = new HashMap<>();
    private static final Map<UUID, Integer> IDLE = new HashMap<>();
    private static final Map<UUID, Integer> SCARE_IN = new HashMap<>();
    private static final String[] WHISPERS = {"ainda aqui?", "eles sabem onde você está", "parar é morrer", "olhe atrás de você", "não adianta se esconder"};

    private DwellerBrain() { }

    public static boolean dweller(Mob m) {
        return m.isAlive() && ((m instanceof StalkerEntity s && !s.isDowned()) || m instanceof DreamMob);
    }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 7) return;
        boolean terror = StalkerWorld.get(server.overworld()).isTransformed();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isSpectator() || !p.isAlive()) continue;
            ServerLevel level = p.serverLevel();
            boolean dream = DistortedEvents.isDistorted(level);
            if (!terror && !dream) continue;
            List<Mob> all = level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(100.0D), DwellerBrain::dweller);
            if (terror && !dream) packAndCamp(p, all);
            lights(level, all, p);
            dread(level, p, all);
            if (terror && !dream) scare(level, p, !all.isEmpty());
        }
    }

    /** Alerta em bando e punição de quem fica parado por muito tempo. */
    private static void packAndCamp(ServerPlayer p, List<Mob> all) {
        boolean hunted = false;
        for (Mob m : all) if (m instanceof StalkerEntity && m.getTarget() == p) { hunted = true; break; }
        if (hunted) {
            for (Mob m : all) if (m instanceof StalkerEntity && m.getTarget() == null && m.distanceTo(p) < 100.0F) m.setTarget(p);
        }
        Vec3 anchor = ANCHOR.get(p.getUUID());
        if (anchor == null || p.position().distanceTo(anchor) > 8.0D) {
            ANCHOR.put(p.getUUID(), p.position());
            IDLE.put(p.getUUID(), 0);
            return;
        }
        int idle = IDLE.merge(p.getUUID(), 20, Integer::sum);
        if (idle >= 3000) { // 2min30 no mesmo lugar: todos os dwellers vêm
            IDLE.put(p.getUUID(), 0);
            for (Mob m : all) if (m instanceof StalkerEntity) m.setTarget(p);
            p.sendSystemMessage(Component.literal("<???> " + new StringBuilder("eles estão a caminho").reverse()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }

    /** Dwellers que caçam apagam as tochas e lanternas por perto. */
    private static void lights(ServerLevel level, List<Mob> all, ServerPlayer p) {
        for (Mob m : all) {
            if (m.getTarget() == null || m.distanceTo(p) > 48.0F) continue;
            BlockPos c = m.blockPosition();
            for (BlockPos bp : BlockPos.betweenClosed(c.offset(-6, -2, -6), c.offset(6, 4, 6))) {
                BlockState s = level.getBlockState(bp);
                if (s.is(Blocks.TORCH) || s.is(Blocks.WALL_TORCH) || s.is(Blocks.SOUL_TORCH) || s.is(Blocks.SOUL_WALL_TORCH)
                        || s.is(Blocks.LANTERN) || s.is(Blocks.SOUL_LANTERN) || s.is(Blocks.REDSTONE_TORCH) || s.is(Blocks.REDSTONE_WALL_TORCH)) {
                    level.destroyBlock(bp.immutable(), false);
                    level.playSound(null, bp, SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 0.8F, 0.8F);
                    break;
                }
            }
        }
    }

    /** Pavor crescente: batimentos e escuridão quando um dwellers está perto; passos às suas costas. */
    private static void dread(ServerLevel level, ServerPlayer p, List<Mob> all) {
        double best = 1.0E9D;
        for (Mob m : all) best = Math.min(best, m.distanceTo(p));
        if (best > 35.0D) return;
        float vol = (float) Math.max(0.3D, 1.6D - best / 25.0D);
        p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, vol, (float) (0.7D + (35.0D - best) / 70.0D));
        if (best < 20.0D && p.getRandom().nextInt(3) == 0) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, false, false));
        if (best > 12.0D && p.getRandom().nextInt(8) == 0) {
            Vec3 back = p.getViewVector(1.0F).multiply(1, 0, 1).normalize().scale(-6.0D);
            level.playSound(null, p.getX() + back.x, p.getY(), p.getZ() + back.z, SoundEvents.GRAVEL_STEP, SoundSource.HOSTILE, 1.2F, 0.6F);
        }
    }

    /** Sustos aleatórios do modo terror a cada 1 a 2 minutos. */
    private static void scare(ServerLevel level, ServerPlayer p, boolean dwellersNear) {
        int left = SCARE_IN.getOrDefault(p.getUUID(), 40 + p.getRandom().nextInt(40)) - 1;
        if (left > 0) { SCARE_IN.put(p.getUUID(), left); return; }
        SCARE_IN.put(p.getUUID(), 60 + p.getRandom().nextInt(60));
        double ang = p.getRandom().nextDouble() * Math.PI * 2.0D;
        double x = p.getX() + Math.cos(ang) * 45.0D, z = p.getZ() + Math.sin(ang) * 45.0D;
        switch (p.getRandom().nextInt(5)) {
            case 0 -> level.playSound(null, x, p.getY(), z, ModSounds.STALKER_SCREAM.get(), SoundSource.HOSTILE, 4.0F, 0.8F);
            case 1 -> p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, false, false));
            case 2 -> {
                if (level.isNight() && level.canSeeSky(p.blockPosition())) {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                    if (bolt != null) { bolt.moveTo(x, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) x, (int) z), z); bolt.setVisualOnly(true); level.addFreshEntity(bolt); }
                }
            }
            case 3 -> p.sendSystemMessage(Component.literal("<???> " + new StringBuilder(WHISPERS[p.getRandom().nextInt(WHISPERS.length)]).reverse()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            default -> level.playSound(null, p.getX() - Math.cos(ang) * 3.0D, p.getY(), p.getZ() - Math.sin(ang) * 3.0D, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.HOSTILE, 1.0F, 0.7F);
        }
    }
}
