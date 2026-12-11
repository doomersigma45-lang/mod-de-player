package br.codex.parasiteassistant.network;

import br.codex.parasiteassistant.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: abre a tela de escolha (kind 0 = finalizar/perdoar o stalker caído; kind 1 = desculpar/não). */
public class OpenChoicePacket {
    private final int entityId;
    private final int kind;

    public OpenChoicePacket(int entityId, int kind) { this.entityId = entityId; this.kind = kind; }

    public static void encode(OpenChoicePacket msg, FriendlyByteBuf buf) { buf.writeVarInt(msg.entityId); buf.writeByte(msg.kind); }
    public static OpenChoicePacket decode(FriendlyByteBuf buf) { return new OpenChoicePacket(buf.readVarInt(), buf.readByte()); }

    public static void handle(OpenChoicePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openChoice(msg.entityId, msg.kind)));
        ctx.get().setPacketHandled(true);
    }
}
