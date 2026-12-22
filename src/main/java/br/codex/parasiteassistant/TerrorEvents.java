package br.codex.parasiteassistant;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Eventos extras do modo terror, inspirados em Wonderland.jar (mensagens ao contrário, estruturas que surgem sozinhas),
 * The Broken Script (jogador "Null", títulos piscando), Flywheel of Terror (animais te encarando, base que revida)
 * e Belowland (ruídos altos sem origem). Só no overworld.
 */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID)
public final class TerrorEvents {
    private static final Map<UUID, Long> NEXT = new HashMap<>();
    private static final Map<UUID, Long> STARE = new HashMap<>();
    private static final Map<UUID, Long> LAST_STRIKE = new HashMap<>();
    private static final List<Object[]> LATER = new ArrayList<>(); // {tick, Runnable}
    private static final String[] BACKWARDS = {"eu estou atrás de você", "não durma hoje", "ele está olhando pela janela", "acorde", "você não deveria ter vindo",
            "está tudo errado aqui", "ninguém mais está aqui", "não olhe para o céu"};

    private static void later(long tick, Runnable r) { synchronized (LATER) { LATER.add(new Object[]{tick, r}); } }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        long now = event.getServer().getTickCount();
        synchronized (LATER) {
            Iterator<Object[]> it = LATER.iterator();
            List<Runnable> run = new ArrayList<>();
            while (it.hasNext()) { Object[] o = it.next(); if ((Long) o[0] <= now) { run.add((Runnable) o[1]); it.remove(); } }
            run.forEach(Runnable::run);
        }
        if (!CorruptionEvents.terror) return;
        for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) {
            if (p.isSpectator() || !p.isAlive() || p.level().dimension() != Level.OVERWORLD) continue;
            Long stare = STARE.get(p.getUUID());
            if (stare != null && now % 5 == 0) {
                if (now > stare) STARE.remove(p.getUUID()); else stareTick(p);
            }
            if (now % 20 != 11) continue;
            Long next = NEXT.get(p.getUUID());
            if (next == null) { NEXT.put(p.getUUID(), now + 1200 + p.getRandom().nextInt(1200)); continue; }
            if (now < next) continue;
            NEXT.put(p.getUUID(), now + 1800 + p.getRandom().nextInt(2400));
            fire(p, (ServerLevel) p.level(), now);
        }
    }

    private static void fire(ServerPlayer p, ServerLevel level, long now) {
        switch (p.getRandom().nextInt(6)) {
            case 0 -> { // mensagem ao contrário de um jogador invisível
                String msg = new StringBuilder(BACKWARDS[p.getRandom().nextInt(BACKWARDS.length)]).reverse().toString();
                p.sendSystemMessage(Component.literal("<Null> " + msg));
            }
            case 1 -> { // Null entra e sai do mundo
                p.sendSystemMessage(Component.translatable("multiplayer.player.joined", "Null").withStyle(ChatFormatting.YELLOW));
                later(now + 200 + p.getRandom().nextInt(200), () ->
                        p.sendSystemMessage(Component.translatable("multiplayer.player.left", "Null").withStyle(ChatFormatting.YELLOW)));
            }
            case 2 -> { // título piscando
                for (int i = 0; i < 4; i++) {
                    final boolean on = i % 2 == 0;
                    later(now + i * 6L, () -> {
                        p.connection.send(new ClientboundSetTitlesAnimationPacket(0, 8, 0));
                        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(on ? "ELE ESTÁ OLHANDO" : "").withStyle(ChatFormatting.DARK_RED)));
                    });
                }
            }
            case 3 -> structure(p, level);
            case 4 -> STARE.put(p.getUUID(), now + 300); // animais e aldeões te encaram por 15 s
            default -> { // barulho alto sem origem, atrás do jogador
                Vec3 back = p.position().subtract(p.getLookAngle().multiply(8.0D, 0.0D, 8.0D));
                level.playSound(null, back.x, back.y, back.z, p.getRandom().nextBoolean() ? SoundEvents.AMBIENT_CAVE.get() : SoundEvents.WARDEN_NEARBY_CLOSEST,
                        SoundSource.AMBIENT, 4.0F, 0.6F);
            }
        }
    }

    private static void stareTick(ServerPlayer p) {
        for (net.minecraft.world.entity.Mob m : p.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(24.0D),
                e -> e instanceof Animal || e instanceof Villager)) {
            m.getNavigation().stop();
            m.getLookControl().setLookAt(p, 60.0F, 60.0F);
        }
    }

    /** Uma pirâmide de tijolos aparece "da noite para o dia" a 40–70 blocos do jogador. */
    private static void structure(ServerPlayer p, ServerLevel level) {
        double ang = p.getRandom().nextDouble() * Math.PI * 2.0D;
        double dist = 40.0D + p.getRandom().nextDouble() * 30.0D;
        int x = (int) (p.getX() + Math.cos(ang) * dist), z = (int) (p.getZ() + Math.sin(ang) * dist);
        if (!level.hasChunkAt(new BlockPos(x, 64, z))) return;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (!level.getFluidState(new BlockPos(x, y - 1, z)).isEmpty()) return;
        for (int layer = 0; layer < 4; layer++) {
            int r = 3 - layer;
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) level.setBlock(new BlockPos(x + dx, y + layer, z + dz), Blocks.BRICKS.defaultBlockState(), 3);
        }
        level.setBlock(new BlockPos(x, y + 4, z), Blocks.JACK_O_LANTERN.defaultBlockState(), 3);
    }

    /** Flywheel of Terror: a casa revida — quebrar blocos perto da própria cama atrai um raio. */
    @SubscribeEvent public static void breakNearBed(BlockEvent.BreakEvent event) {
        if (!CorruptionEvents.terror || !(event.getPlayer() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel level)) return;
        if (level.dimension() != Level.OVERWORLD || p.isCreative()) return;
        BlockPos bed = p.getRespawnPosition();
        if (bed == null || bed.distSqr(event.getPos()) > 144.0D || p.getRandom().nextInt(10) != 0) return;
        long now = level.getGameTime();
        Long last = LAST_STRIKE.get(p.getUUID());
        if (last != null && now - last < 600) return;
        LAST_STRIKE.put(p.getUUID(), now);
        p.sendSystemMessage(Component.literal("<parasite_player> Esta casa não é mais sua.").withStyle(ChatFormatting.DARK_RED));
        later(level.getServer().getTickCount() + 40, () -> {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) { bolt.moveTo(Vec3.atBottomCenterOf(event.getPos())); level.addFreshEntity(bolt); }
        });
    }

    private TerrorEvents() { }
}
