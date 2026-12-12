package br.codex.parasiteassistant;

import br.codex.parasiteassistant.entity.BlackHandEntity;
import br.codex.parasiteassistant.entity.ModEntities;
import br.codex.parasiteassistant.fluid.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/** Modo terror: a água vira líquido negro que puxa para o fundo, e mãos pretas puxam quem chega perto. */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID)
public class DarkWaterEvents {
    private static boolean isDark(ServerLevel level, BlockPos pos) {
        return level.getFluidState(pos).getFluidType() == ModFluids.DARK_TYPE.get();
    }

    @SubscribeEvent public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        ServerLevel level = player.serverLevel();
        if (player.getServer().getTickCount() < 40) return;
        boolean survival = !player.isCreative() && !player.isSpectator();

        // dentro do líquido: afunda sem parar e leva dano
        if (survival && isDark(level, player.blockPosition())) {
            Vec3 m = player.getDeltaMovement();
            player.setDeltaMovement(m.x * 0.8D, -0.12D, m.z * 0.8D);
            player.hurtMarked = true;
            if (player.tickCount % 10 == 0) player.hurt(player.damageSources().magic(), 1.5F);
        }

        // troca água <-> líquido negro, aos poucos, ao redor do jogador
        if (player.tickCount % 5 == 0) {
            RandomSource r = level.random;
            for (int i = 0; i < 400; i++) {
                BlockPos pos = player.blockPosition().offset(r.nextInt(81) - 40, r.nextInt(41) - 20, r.nextInt(81) - 40);
                if (!level.isLoaded(pos)) continue;
                BlockState st = level.getBlockState(pos);
                if (CorruptionEvents.terror) {
                    if (st.is(Blocks.WATER) && st.getFluidState().isSource())
                        level.setBlock(pos, ModFluids.DARK_BLOCK.get().defaultBlockState(), 3);
                } else if (st.is(ModFluids.DARK_BLOCK.get()) && st.getFluidState().isSource()) {
                    level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
                }
            }
        }

        // mão preta sai do líquido quando o jogador chega perto
        if (survival && CorruptionEvents.terror && player.tickCount % 20 == 0 && !isDark(level, player.blockPosition())
                && level.random.nextInt(4) == 0
                && level.getEntitiesOfClass(BlackHandEntity.class, player.getBoundingBox().inflate(10.0D)).isEmpty()) {
            List<BlockPos> spots = new ArrayList<>();
            BlockPos base = player.blockPosition();
            for (int dx = -4; dx <= 4; dx++)
                for (int dz = -4; dz <= 4; dz++)
                    for (int dy = -2; dy <= 1; dy++) {
                        BlockPos pos = base.offset(dx, dy, dz);
                        if (isDark(level, pos) && level.getBlockState(pos.above()).isAir()) spots.add(pos);
                    }
            if (!spots.isEmpty()) {
                BlockPos spot = spots.get(level.random.nextInt(spots.size()));
                BlackHandEntity hand = new BlackHandEntity(ModEntities.BLACK_HAND.get(), level);
                float yaw = (float) (Mth.atan2(player.getZ() - (spot.getZ() + 0.5D), player.getX() - (spot.getX() + 0.5D)) * 57.29578D) - 90.0F;
                hand.moveTo(spot.getX() + 0.5D, spot.getY() + 0.85D, spot.getZ() + 0.5D, yaw, 0.0F);
                level.addFreshEntity(hand);
            }
        }
    }

    private DarkWaterEvents() { }
}
