package br.codex.parasiteassistant;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Dados do assistente guardados no jogador (na tag PlayerPersisted, que sobrevive à morte). */
public final class AssistantData {
    public static final String ACTIVE = "parasiteassistant_active";
    public static final String MOOD = "parasiteassistant_mood";
    public static final String RESPAWN_AT = "parasiteassistant_respawn_at";
    public static final String INVENTORY = "parasiteassistant_inventory";
    public static final String NETHERITE = "parasiteassistant_netherite";
    public static final String UUID_KEY = "parasiteassistant_uuid";

    public static CompoundTag of(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG, 10)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        CompoundTag data = root.getCompound(Player.PERSISTED_NBT_TAG);
        // migra saves antigos, onde os valores ficavam direto na raiz
        if (!data.contains(ACTIVE) && root.contains(ACTIVE)) {
            data.putBoolean(ACTIVE, root.getBoolean(ACTIVE));
            data.putLong(RESPAWN_AT, root.getLong(RESPAWN_AT));
            if (root.contains(MOOD)) data.putInt(MOOD, root.getInt(MOOD));
        }
        return data;
    }

    /** Procura o assistente do jogador em todas as dimensões carregadas. */
    public static br.codex.parasiteassistant.entity.ParasitePlayerEntity find(ServerPlayer player) {
        for (net.minecraft.server.level.ServerLevel level : player.server.getAllLevels()) {
            for (net.minecraft.world.entity.Entity entity : level.getAllEntities()) {
                if (entity instanceof br.codex.parasiteassistant.entity.ParasitePlayerEntity a && a.isAlive() && !a.isRemoved()
                        && player.getUUID().equals(a.getOwnerUUID())) return a;
            }
        }
        return null;
    }

    private AssistantData() { }
}
