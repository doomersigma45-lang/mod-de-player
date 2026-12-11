package br.codex.parasiteassistant.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** Bússola do Nether: na mão, mostra a distância até os detritos ancestrais mais próximos (carregados, ~48 blocos). */
public class NetherCompassItem extends Item {
    public NetherCompassItem(Properties properties) { super(properties); }

    @Override public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (level.isClientSide || !(entity instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        if (!selected && player.getOffhandItem() != stack) return;
        double best = nearest(level, player);
        player.displayClientMessage(best < 0
                ? Component.literal("Bússola do Nether: nenhum detrito ancestral por perto")
                : Component.literal("Bússola do Nether: detrito ancestral a " + (int) Math.round(best) + " blocos"), true);
    }

    private static double nearest(Level level, ServerPlayer player) {
        int cx = player.blockPosition().getX() >> 4, cz = player.blockPosition().getZ() >> 4;
        double bestSqr = Double.MAX_VALUE;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(cx + dx, cz + dz);
            if (chunk == null) continue;
            LevelChunkSection[] sections = chunk.getSections();
            for (int i = 0; i < sections.length; i++) {
                LevelChunkSection section = sections[i];
                if (section.hasOnlyAir() || !section.maybeHas(s -> s.is(Blocks.ANCIENT_DEBRIS))) continue;
                int baseX = (cx + dx) << 4, baseY = (chunk.getMinSection() + i) << 4, baseZ = (cz + dz) << 4;
                for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) {
                    if (!section.getBlockState(x, y, z).is(Blocks.ANCIENT_DEBRIS)) continue;
                    double d = player.distanceToSqr(baseX + x + 0.5D, baseY + y + 0.5D, baseZ + z + 0.5D);
                    if (d < bestSqr) bestSqr = d;
                }
            }
        }
        return bestSqr == Double.MAX_VALUE ? -1.0D : Math.sqrt(bestSqr);
    }
}
