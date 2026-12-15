package br.codex.parasiteassistant.client;

import br.codex.parasiteassistant.ParasiteAssistant;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.util.Map;

/** Põe a skin do parasite_player na entrada dele da lista de jogadores (TAB), para aparecer o rosto certo. */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID, value = Dist.CLIENT)
public final class TabFace {
    private static final ResourceLocation SKIN = new ResourceLocation(ParasiteAssistant.MODID, "textures/entity/parasite_player.png");
    private static Field texturesField;
    private static boolean failed;

    private TabFace() { }

    @SuppressWarnings("unchecked")
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || failed) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null || mc.level == null || mc.level.getGameTime() % 20 != 0) return;
        try {
            if (texturesField == null) { // o único campo Map do PlayerInfo guarda as texturas (acha pelo tipo, sem depender de nomes ofuscados)
                for (Field f : PlayerInfo.class.getDeclaredFields()) {
                    if (Map.class.isAssignableFrom(f.getType())) { f.setAccessible(true); texturesField = f; break; }
                }
                if (texturesField == null) { failed = true; return; }
            }
            for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
                if (!"parasite_player".equals(info.getProfile().getName())) continue;
                Map<MinecraftProfileTexture.Type, ResourceLocation> map = (Map<MinecraftProfileTexture.Type, ResourceLocation>) texturesField.get(info);
                if (!SKIN.equals(map.get(MinecraftProfileTexture.Type.SKIN))) map.put(MinecraftProfileTexture.Type.SKIN, SKIN);
            }
        } catch (Exception | LinkageError e) {
            failed = true;
        }
    }
}
