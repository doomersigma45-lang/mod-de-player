package br.codex.parasiteassistant;

import br.codex.parasiteassistant.entity.ParasitePlayerEntity;
import br.codex.parasiteassistant.entity.StalkerEntity;
import br.codex.parasiteassistant.network.ModNetwork;
import br.codex.parasiteassistant.network.OpenChoicePacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

/** Destino de um stalker caído: finalizar (morre de verdade) ou perdoar (volta a ser o assistente). */
public final class StalkerFate {
    public static void execute(ServerPlayer player, StalkerEntity stalker) {
        stalker.execute(player);
    }

    public static void forgive(ServerPlayer player, StalkerEntity stalker) {
        ServerLevel level = player.serverLevel();
        Vec3 pos = stalker.position();
        float yRot = stalker.getYRot();
        StalkerWorld world = StalkerWorld.get(level);
        world.setTransformed(false);       // o assistente pode existir de novo
        world.setNaturalSpawns(false);     // e os stalkers param de surgir
        stalker.discard();
        CompoundTag data = AssistantData.of(player);
        data.putBoolean(AssistantData.ACTIVE, false);
        data.putInt(AssistantData.MOOD, 0);
        GameplayEvents.ensureAssistant(player);
        ParasitePlayerEntity assistant = AssistantData.find(player);
        if (assistant == null) return;
        assistant.moveTo(pos.x, pos.y, pos.z, yRot, 0.0F);
        assistant.setMoodFromSave(0);
        assistant.setApologyPending(true);
        assistant.sayToOwner("Você me machucou e me irritou... Peça desculpas.");
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenChoicePacket(assistant.getId(), 1));
        player.sendSystemMessage(Component.literal("O stalker voltou ao normal."));
    }

    private StalkerFate() { }
}
