package br.codex.parasiteassistant.network;

import br.codex.parasiteassistant.entity.ParasitePlayerEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Pacote cliente -> servidor enviado pelo menu do parasite_player. */
public class ActionPacket {
    private final int entityId;
    private final int action;
    private final int param;

    public ActionPacket(int entityId, int action, int param) {
        this.entityId = entityId;
        this.action = action;
        this.param = param;
    }

    public static void encode(ActionPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeByte(msg.action);
        buf.writeByte(msg.param);
    }

    public static ActionPacket decode(FriendlyByteBuf buf) {
        return new ActionPacket(buf.readVarInt(), buf.readByte(), buf.readByte());
    }

    public static void handle(ActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            Entity entity = player.level().getEntity(msg.entityId);
            if (entity instanceof ParasitePlayerEntity assistant && assistant.isOwnedBy(player)
                    && assistant.distanceToSqr(player) < 144.0D) {
                assistant.handleMenuAction(player, msg.action, msg.param);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
