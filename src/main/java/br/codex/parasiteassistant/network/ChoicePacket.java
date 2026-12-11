package br.codex.parasiteassistant.network;

import br.codex.parasiteassistant.StalkerFate;
import br.codex.parasiteassistant.entity.ParasitePlayerEntity;
import br.codex.parasiteassistant.entity.StalkerEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: escolha feita na tela (kind 0: 0 = finalizar, 1 = perdoar; kind 1: 0 = desculpar, 1 = não). */
public class ChoicePacket {
    private final int entityId, kind, choice;

    public ChoicePacket(int entityId, int kind, int choice) { this.entityId = entityId; this.kind = kind; this.choice = choice; }

    public static void encode(ChoicePacket msg, FriendlyByteBuf buf) { buf.writeVarInt(msg.entityId); buf.writeByte(msg.kind); buf.writeByte(msg.choice); }
    public static ChoicePacket decode(FriendlyByteBuf buf) { return new ChoicePacket(buf.readVarInt(), buf.readByte(), buf.readByte()); }

    public static void handle(ChoicePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            Entity entity = player.level().getEntity(msg.entityId);
            if (entity == null || entity.distanceToSqr(player) > 144.0D) return;
            if (msg.kind == 0 && entity instanceof StalkerEntity stalker && stalker.isDowned()) {
                if (msg.choice == 0) StalkerFate.execute(player, stalker);
                else StalkerFate.forgive(player, stalker);
            } else if (msg.kind == 1 && entity instanceof ParasitePlayerEntity assistant && assistant.isOwnedBy(player) && assistant.isApologyPending()) {
                assistant.resolveApology(msg.choice == 0);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
