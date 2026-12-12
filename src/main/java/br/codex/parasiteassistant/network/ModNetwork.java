package br.codex.parasiteassistant.network;

import br.codex.parasiteassistant.ParasiteAssistant;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ParasiteAssistant.MODID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        CHANNEL.registerMessage(0, ActionPacket.class, ActionPacket::encode, ActionPacket::decode, ActionPacket::handle);
        CHANNEL.registerMessage(1, CallPacket.class, CallPacket::encode, CallPacket::decode, CallPacket::handle);
        CHANNEL.registerMessage(2, OpenChoicePacket.class, OpenChoicePacket::encode, OpenChoicePacket::decode, OpenChoicePacket::handle);
        CHANNEL.registerMessage(3, ChoicePacket.class, ChoicePacket::encode, ChoicePacket::decode, ChoicePacket::handle);
        CHANNEL.registerMessage(4, CorruptionPacket.class, CorruptionPacket::encode, CorruptionPacket::decode, CorruptionPacket::handle);
    }

    private ModNetwork() { }
}
