package br.codex.parasiteassistant.client;

import br.codex.parasiteassistant.ParasiteAssistant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Neblina e cor do céu de cada dimensão distorcida. */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID, value = Dist.CLIENT)
public final class DimensionFx {
    public static boolean in(String name) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.dimension().location().getNamespace().equals(ParasiteAssistant.MODID)
                && mc.level.dimension().location().getPath().equals(name);
    }

    @SubscribeEvent public static void fog(ViewportEvent.RenderFog event) {
        float near, far;
        if (in("fogcore")) { near = 0.0F; far = 24.0F; }
        else if (in("industrial_hell")) { near = 6.0F; far = 48.0F; }
        else if (in("terror")) { near = 0.0F; far = 22.0F; }
        else return;
        event.setNearPlaneDistance(near);
        event.setFarPlaneDistance(far);
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent public static void color(ViewportEvent.ComputeFogColor event) {
        if (in("fogcore")) set(event, 0.62F, 0.65F, 0.68F);
        else if (in("industrial_hell")) set(event, 0.35F, 0.16F, 0.07F);
        else if (in("terror")) set(event, 0.0F, 0.0F, 0.0F);
    }

    private static void set(ViewportEvent.ComputeFogColor e, float r, float g, float b) {
        e.setRed(r); e.setGreen(g); e.setBlue(b);
    }

    private DimensionFx() { }
}
