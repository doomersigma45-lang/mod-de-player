package br.codex.parasiteassistant.client;

import br.codex.parasiteassistant.CorruptionEvents;
import br.codex.parasiteassistant.ParasiteAssistant;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Céu cinza, neblina, olho no lugar do sol e chuva de partículas pretas enquanto o mundo está corrompido. */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID, value = Dist.CLIENT)
public final class CorruptionSky {
    private static final int FRAMES = 23;
    private static final ResourceLocation[] EYE = new ResourceLocation[FRAMES];
    static {
        for (int i = 0; i < FRAMES; i++) EYE[i] = new ResourceLocation(ParasiteAssistant.MODID, String.format("textures/environment/eye_%02d.png", i));
    }

    private static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return ClientCorruption.step > 0 && mc.level != null && CorruptionEvents.affects(mc.level);
    }

    private static float day(ClientLevel level, float partial) {
        float t = level.getTimeOfDay(partial);
        return Mth.clamp(Mth.cos(t * Mth.TWO_PI) * 2.0F + 0.5F, 0.0F, 1.0F);
    }

    @SubscribeEvent public static void sky(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || !active()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level.dimension() != Level.OVERWORLD) return;
        float partial = event.getPartialTick();
        float strength = Math.min(1.0F, ClientCorruption.step / 6.0F);
        float day = day(level, partial);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // cúpula cinza (só de dia)
        float a = day * strength * 0.97F;
        if (a > 0.01F) {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            Matrix4f m = pose.last().pose();
            BufferBuilder b = Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            float s = 90.0F;
            float[][] f = {
                    {-s, -s, -s, s, -s, -s, s, -s, s, -s, -s, s},
                    {-s, s, -s, -s, s, s, s, s, s, s, s, -s},
                    {-s, -s, -s, -s, s, -s, s, s, -s, s, -s, -s},
                    {-s, -s, s, s, -s, s, s, s, s, -s, s, s},
                    {-s, -s, -s, -s, -s, s, -s, s, s, -s, s, -s},
                    {s, -s, -s, s, s, -s, s, s, s, s, -s, s}};
            for (float[] q : f)
                for (int i = 0; i < 4; i++) b.vertex(m, q[i * 3], q[i * 3 + 1], q[i * 3 + 2]).color(0.52F, 0.53F, 0.55F, a).endVertex();
            BufferUploader.drawWithShader(b.end());
        }

        // olho no lugar do sol
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.XP.rotationDegrees(level.getTimeOfDay(partial) * 360.0F));
        Matrix4f m = pose.last().pose();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, EYE[(int) ((level.getGameTime() / 3) % FRAMES)]);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, strength);
        float k = 38.0F, y = 80.0F;
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        b.vertex(m, -k, y, -k).uv(0.0F, 0.0F).endVertex();
        b.vertex(m, k, y, -k).uv(1.0F, 0.0F).endVertex();
        b.vertex(m, k, y, k).uv(1.0F, 1.0F).endVertex();
        b.vertex(m, -k, y, k).uv(0.0F, 1.0F).endVertex();
        BufferUploader.drawWithShader(b.end());
        pose.popPose();

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        pose.popPose();
    }

    @SubscribeEvent public static void fog(ViewportEvent.RenderFog event) {
        if (!active()) return;
        float l = ClientCorruption.step / 20.0F;
        float far = Math.min(event.getFarPlaneDistance(), 140.0F - 100.0F * l);
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), 4.0F * (1.0F - l)));
        event.setFarPlaneDistance(far);
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent public static void color(ViewportEvent.ComputeFogColor event) {
        if (!active()) return;
        Minecraft mc = Minecraft.getInstance();
        float k = Math.min(1.0F, ClientCorruption.step / 6.0F);
        float d = mc.level.dimension() == Level.OVERWORLD ? day(mc.level, (float) event.getPartialTick()) : 0.0F;
        float t = k * (0.35F + 0.65F * d);
        event.setRed(Mth.lerp(t, event.getRed(), 0.5F));
        event.setGreen(Mth.lerp(t, event.getGreen(), 0.5F));
        event.setBlue(Mth.lerp(t, event.getBlue(), 0.52F));
    }

    private static final DustParticleOptions BLACK = new DustParticleOptions(new Vector3f(0.0F, 0.0F, 0.0F), 1.6F);

    @SubscribeEvent public static void particles(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !active()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.isPaused()) return;
        ClientLevel level = mc.level;
        int count = 2 + ClientCorruption.step / 3;
        for (int i = 0; i < count; i++) {
            double x = mc.player.getX() + (level.random.nextDouble() - 0.5D) * 36.0D;
            double z = mc.player.getZ() + (level.random.nextDouble() - 0.5D) * 36.0D;
            double y = mc.player.getY() + 12.0D + level.random.nextDouble() * 8.0D;
            if (level.dimension() == Level.OVERWORLD && !level.canSeeSky(BlockPos.containing(x, mc.player.getY() + 2.0D, z))) continue;
            level.addParticle(BLACK, x, y, z, 0.0D, -1.0D, 0.0D);
        }
    }

    private CorruptionSky() { }
}
