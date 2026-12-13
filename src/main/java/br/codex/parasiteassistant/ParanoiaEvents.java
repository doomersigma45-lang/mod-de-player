package br.codex.parasiteassistant;

import br.codex.parasiteassistant.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Paranoia do modo terror (assistente já virou stalker): sensação de ser observado, silêncios, mensagens invertidas,
 * blocos sumindo abaixo da camada 60, mudanças de horário, estruturas com pistas e, perto do dia 15, perseguições.
 * A intensidade cresce de 0 a 1 ao longo de 15 dias de jogo desde a transformação.
 */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID)
public class ParanoiaEvents {
    private static final long DAY = 24000L;
    private static final Map<UUID, Long> NEXT = new HashMap<>();

    private static final String[] WHISPERS = {"I can see you", "Do not look back", "Why did you stop?", "It is not your world anymore",
            "Keep digging", "Listen", "Someone is standing behind you", "He kept the photo"};

    /** Pistas da história, uma por estrutura, em ordem. */
    private static final String[][] CLUES = {
            {"DAY 1", "HE ONLY WANTED", "TO HELP"},
            {"HE KEPT THE", "PHOTO. HE KEPT", "ALL OF THEM"},
            {"THE WATER", "REMEMBERS WHERE", "HE WENT"},
            {"DO NOT TRUST", "THOSE WHO FOLLOW", "SILENTLY"},
            {"THE TREES GAVE", "UP THEIR LEAVES", "FIRST"},
            {"UNDER LAYER 60", "THE STONE IS", "LISTENING"},
            {"FORGIVENESS", "HAS A PRICE"},
            {"HE IS STILL", "HERE. LOOK", "BEHIND YOU"},
            {"THERE IS NO", "DAY 16"}
    };

    private static double intensity(ServerLevel level, StalkerWorld world) {
        long now = level.getGameTime();
        if (world.terrorStart() <= 0) world.setTerrorStart(Math.max(1L, now));
        return Math.max(0.0D, Math.min(1.0D, (now - world.terrorStart()) / (double) (DAY * 15L)));
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 11) return;
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD || player.isSpectator()) return;
        StalkerWorld world = StalkerWorld.get(level);
        if (!world.isTransformed()) return;
        double k = intensity(level, world);
        long now = level.getGameTime();
        Long next = NEXT.get(player.getUUID());
        if (next == null) { NEXT.put(player.getUUID(), now + 1200L); return; }
        if (now < next) return;
        // começa raro (a cada ~2 min) e chega a quase um evento por minuto no dia 15
        NEXT.put(player.getUUID(), now + (long) ((150.0D - 90.0D * k) * 20.0D) + level.random.nextInt(600));

        int roll = level.random.nextInt(100);
        boolean underground = player.getY() < 60.0D;
        if (player.isSleeping()) { sound(level, player); return; }
        if (k >= 0.8D && roll < 14) { StalkerEvents.spawnStalker(level, player, 28.0D, 40.0D, true); return; }
        if (k >= 0.35D && roll < 36) { structure(level, player, world, k); return; }
        if (k >= 0.2D && roll < 44) { timeJump(level); return; }
        if (underground && roll < 62) { vanish(level, player); return; }
        if (k >= 0.1D && roll < 70) { player.connection.send(new ClientboundStopSoundPacket(null, null)); return; }
        if (roll < 85) { whisper(player); return; }
        sound(level, player);
    }

    private static void sound(ServerLevel level, ServerPlayer player) {
        SoundEvent[] pool = {SoundEvents.ENDERMAN_STARE, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundEvents.WARDEN_NEARBY_CLOSE,
                SoundEvents.ENDERMAN_SCREAM, SoundEvents.STONE_STEP, br.codex.parasiteassistant.ModSounds.STALKER_IDLE.get()};
        Vec3 behind = player.getLookAngle().multiply(-1.0D, 0.0D, -1.0D).normalize().scale(6.0D + level.random.nextInt(8));
        SoundEvent s = pool[level.random.nextInt(pool.length)];
        level.playSound(null, player.getX() + behind.x, player.getY(), player.getZ() + behind.z, s, SoundSource.AMBIENT,
                1.2F, 0.6F + level.random.nextFloat() * 0.3F);
    }

    private static void whisper(ServerPlayer player) {
        String line = WHISPERS[player.getRandom().nextInt(WHISPERS.length)];
        String reversed = new StringBuilder(line).reverse().toString();
        player.sendSystemMessage(Component.literal("<???> " + reversed).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }

    /** Abaixo da camada 60: um bloco exposto por perto simplesmente some (tochas também). */
    private static void vanish(ServerLevel level, ServerPlayer player) {
        for (int i = 0; i < 40; i++) {
            BlockPos pos = player.blockPosition().offset(level.random.nextInt(15) - 7, level.random.nextInt(6) - 2, level.random.nextInt(15) - 7);
            if (pos.distSqr(player.blockPosition()) < 9) continue;
            BlockState st = level.getBlockState(pos);
            if (st.isAir() || !st.getFluidState().isEmpty() || level.getBlockEntity(pos) != null) continue;
            float hardness = st.getDestroySpeed(level, pos);
            if (hardness < 0.0F || hardness > 10.0F) continue;
            boolean exposed = false;
            for (Direction d : Direction.values()) if (level.getBlockState(pos.relative(d)).isAir()) { exposed = true; break; }
            if (!exposed) continue;
            level.removeBlock(pos, false);
            return;
        }
    }

    /** Mudança repentina de horário (noite de repente, ou o dia volta de uma vez). */
    private static void timeJump(ServerLevel level) {
        long t = level.getDayTime();
        long start = t - t % DAY;
        level.setDayTime((t % DAY) < 12000L ? start + 14000L : start + DAY + 1000L);
    }

    /** Estrutura que surge do nada longe do jogador, com uma pista da história numa placa. */
    private static void structure(ServerLevel level, ServerPlayer player, StalkerWorld world, double k) {
        double angle = level.random.nextDouble() * Math.PI * 2.0D;
        double dist = 30.0D + level.random.nextDouble() * 30.0D;
        BlockPos column = BlockPos.containing(player.getX() + Math.cos(angle) * dist, 0, player.getZ() + Math.sin(angle) * dist);
        if (!level.hasChunkAt(column)) return;
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        if (!level.getBlockState(pos.below()).isSolidRender(level, pos.below()) || !level.getFluidState(pos).isEmpty()
                || !level.getBlockState(pos).isAir() || !level.getBlockState(pos.above(3)).isAir()) return;
        BlockPos signPos;
        if (k >= 0.6D && level.random.nextBoolean()) { // uma porta sozinha no meio do nada, com a placa ao lado
            level.setBlock(pos, Blocks.OAK_DOOR.defaultBlockState(), 3);
            level.setBlock(pos.above(), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
            signPos = pos.east();
            if (!level.getBlockState(signPos.below()).isSolidRender(level, signPos.below()) || !level.getBlockState(signPos).isAir()) return;
        } else { // pilar de blackstone com a placa no topo
            for (int i = 0; i < 3; i++) level.setBlock(pos.above(i), Blocks.BLACKSTONE.defaultBlockState(), 3);
            signPos = pos.above(3);
        }
        level.setBlock(signPos, Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, level.random.nextInt(16)), 3);
        if (level.getBlockEntity(signPos) instanceof SignBlockEntity sign) {
            String[] lines = CLUES[world.nextClue() % CLUES.length];
            SignText text = new SignText();
            for (int i = 0; i < lines.length && i < 4; i++) text = text.setMessage(i, Component.literal(lines[i]));
            sign.setText(text, true);
            sign.setChanged();
            level.sendBlockUpdated(signPos, level.getBlockState(signPos), level.getBlockState(signPos), 3);
        }
    }

    /** Ao acordar, às vezes ele conta que ficou ao lado da cama. */
    @SubscribeEvent public static void wake(PlayerWakeUpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ServerLevel level = player.serverLevel();
        StalkerWorld world = StalkerWorld.get(level);
        if (!world.isTransformed() || level.random.nextInt(3) != 0) return;
        player.sendSystemMessage(Component.literal("<parasite_player> Eu fiquei ao lado da sua cama a noite inteira.").withStyle(ChatFormatting.DARK_RED));
        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_STARE, SoundSource.AMBIENT, 1.0F, 0.6F);
    }

    /** Minerando fundo: de vez em quando se ouvem passos atrás de você. */
    @SubscribeEvent public static void mining(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.getY() >= 60.0D) return;
        ServerLevel level = player.serverLevel();
        if (level.random.nextInt(14) != 0 || !StalkerWorld.get(level).isTransformed()) return;
        Vec3 behind = player.getLookAngle().multiply(-1.0D, 0.0D, -1.0D).normalize().scale(3.0D);
        level.playSound(null, player.getX() + behind.x, player.getY(), player.getZ() + behind.z, SoundEvents.STONE_STEP, SoundSource.HOSTILE, 1.0F, 0.6F);
    }

    private ParanoiaEvents() { }
}
