package br.codex.parasiteassistant.block;

import br.codex.parasiteassistant.entity.ParasitePlayerEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class TvBlockEntity extends BlockEntity {
    public static final int INTERVAL_TICKS = 2400; // 2 minutos
    public static final int RANGE = 24;
    private int timer;

    public TvBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.TV_ENTITY.get(), pos, state);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, TvBlockEntity tv) {
        if (!state.getValue(TvBlock.ON)) return;
        if (++tv.timer < INTERVAL_TICKS) return;
        tv.timer = 0;
        tv.setChanged();
        AABB box = new AABB(pos).inflate(RANGE);
        for (ParasitePlayerEntity assistant : level.getEntitiesOfClass(ParasitePlayerEntity.class, box)) {
            assistant.changeMood(3);
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Timer", timer);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        timer = tag.getInt("Timer");
    }
}
