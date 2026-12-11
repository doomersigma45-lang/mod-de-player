package br.codex.parasiteassistant.network;

import br.codex.parasiteassistant.AssistantData;
import br.codex.parasiteassistant.entity.ParasitePlayerEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Pacote cliente -> servidor da tecla K: o assistente se teletransporta para perto do jogador. */
public class CallPacket {
    public static void encode(CallPacket msg, FriendlyByteBuf buf) { }
    public static CallPacket decode(FriendlyByteBuf buf) { return new CallPacket(); }

    public static void handle(CallPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            ParasitePlayerEntity assistant = AssistantData.find(player);
            if (assistant == null) {
                player.displayClientMessage(Component.literal("Não encontrei o assistente."), true);
                return;
            }
            if (assistant.isTerrorMode()) {
                player.displayClientMessage(Component.literal("Ele não atende você com esse humor."), true);
                return;
            }
            if (assistant.level() != player.serverLevel()) {
                Entity moved = assistant.changeDimension(player.serverLevel());
                if (!(moved instanceof ParasitePlayerEntity m)) return;
                assistant = m;
            }
            assistant.getNavigation().stop();
            assistant.setTarget(null);
            assistant.teleportTo(player.getX() + 1.0D, player.getY(), player.getZ() + 1.0D);
            assistant.fallDistance = 0.0F;
            player.displayClientMessage(Component.literal("O assistente veio até você."), true);
        });
        ctx.get().setPacketHandled(true);
    }
}
