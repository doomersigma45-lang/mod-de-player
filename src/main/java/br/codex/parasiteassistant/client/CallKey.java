package br.codex.parasiteassistant.client;

import br.codex.parasiteassistant.ParasiteAssistant;
import br.codex.parasiteassistant.network.CallPacket;
import br.codex.parasiteassistant.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID, value = Dist.CLIENT)
public final class CallKey {
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        while (ClientSetup.CALL_KEY.consumeClick()) {
            if (mc.player != null && mc.screen == null) ModNetwork.CHANNEL.sendToServer(new CallPacket());
        }
    }

    private CallKey() { }
}
