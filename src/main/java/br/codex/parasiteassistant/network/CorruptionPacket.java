package br.codex.parasiteassistant.network;

import br.codex.parasiteassistant.client.ClientCorruption;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> clientes: nível de corrupção do mundo (0..20). */
public class CorruptionPacket {
    private final int step;
    public CorruptionPacket(int step) { this.step = step; }
    public static void encode(CorruptionPacket m, FriendlyByteBuf buf) { buf.writeByte(m.step); }
    public static CorruptionPacket decode(FriendlyByteBuf buf) { return new CorruptionPacket(buf.readByte()); }
    public static void handle(CorruptionPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientCorruption.set(m.step)));
        ctx.get().setPacketHandled(true);
    }
}
