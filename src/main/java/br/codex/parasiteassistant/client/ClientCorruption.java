package br.codex.parasiteassistant.client;

import br.codex.parasiteassistant.ParasiteAssistant;
import br.codex.parasiteassistant.entity.ParasitePlayerEntity;
import br.codex.parasiteassistant.entity.StalkerEntity;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.model.EntityModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.WeakHashMap;

/** Lado cliente da corrupção: texturas escurecidas, mobs deformados com camada preta e sons trocados. */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID, value = Dist.CLIENT)
public class ClientCorruption {
    public static volatile int step;
    private static final Map<SpriteContents, int[][]> ORIGINAL = new WeakHashMap<>();
    private static Field mipField;
    private static boolean mipFailed;

    private static volatile int rawStep;

    public static void set(int newStep) {
        rawStep = newStep;
        refresh();
    }

    /** A corrupção vale no overworld, nether e end: nas outras dimensões o passo efetivo é 0. */
    private static void refresh() {
        Minecraft mc = Minecraft.getInstance();
        int eff = mc.level != null && br.codex.parasiteassistant.CorruptionEvents.affects(mc.level) ? rawStep : 0;
        if (eff == step) return;
        step = eff;
        applyAtlas(mc.getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS));
    }

    private static boolean immune(String path) {
        return path.contains("iron") || path.contains("diamond") || path.contains("netherite");
    }

    private static int invert(int p, float t) {
        int a = (p >>> 24) & 255;
        int r = p & 255, g = (p >> 8) & 255, b = (p >> 16) & 255;
        r = (int) (r + (255 - 2 * r) * t);
        g = (int) (g + (255 - 2 * g) * t);
        b = (int) (b + (255 - 2 * b) * t);
        return (a << 24) | (b << 16) | (g << 8) | r;
    }

    private static int shade(int p, float level, float thr) {
        int a = (p >>> 24) & 255;
        if (level >= thr) return a << 24;
        float t = level / thr;
        int r = p & 255, g = (p >> 8) & 255, b = (p >> 16) & 255;
        float gray = r * 0.3F + g * 0.59F + b * 0.11F;
        float k = 1.0F - 0.75F * t;
        r = (int) ((r + (gray - r) * t) * k);
        g = (int) ((g + (gray - g) * t) * k);
        b = (int) ((b + (gray - b) * t) * k);
        return (a << 24) | (b << 16) | (g << 8) | r;
    }

    // ---- texturas Golden Days na dimensão old_minecraft (troca de pixels do atlas) ----
    private static volatile boolean golden;
    private static final Map<String, int[]> GOLDEN = new java.util.HashMap<>();

    private static int[] goldenPixels(String path) {
        if (GOLDEN.containsKey(path)) return GOLDEN.get(path);
        int[] px = null;
        try {
            var res = Minecraft.getInstance().getResourceManager().getResource(new ResourceLocation(ParasiteAssistant.MODID, "golden/" + path + ".png"));
            if (res.isPresent()) {
                try (var in = res.get().open(); NativeImage img = NativeImage.read(in)) {
                    if (img.getWidth() == 16 && img.getHeight() == 16) {
                        px = new int[256];
                        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px[y * 16 + x] = img.getPixelRGBA(x, y);
                    }
                }
            }
        } catch (Throwable ignored) { }
        GOLDEN.put(path, px);
        return px;
    }

    @SubscribeEvent public static void goldenTick(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        refresh();
        boolean want = DimensionFx.in("old_minecraft");
        if (want == golden) return;
        golden = want;
        applyAtlas(Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS));
    }

    /** Reescreve os pixels do atlas de blocos/itens: Golden Days (se ativo) e corrupção (nada de ferro, diamante ou netherite). */
    @SuppressWarnings("unchecked")
    public static void applyAtlas(TextureAtlas atlas) {
        if (atlas == null || mipFailed) return;
        try {
            if (mipField == null) mipField = ObfuscationReflectionHelper.findField(SpriteContents.class, "byMipLevel");
            float level = step / 20.0F;
            atlas.bind();
            for (ResourceLocation loc : atlas.getTextureLocations()) {
                String path = loc.getPath();
                if (!(path.startsWith("block/") || path.startsWith("item/"))) continue;
                boolean immune = immune(path);
                boolean block = path.startsWith("block/");
                float inv = block && !immune ? Math.min(1.0F, level * 4.0F) : 0.0F;
                int[] gold = golden ? goldenPixels(path) : null;
                TextureAtlasSprite sprite = atlas.getSprite(loc);
                SpriteContents contents = sprite.contents();
                if (contents.getUniqueFrames().count() > 1) continue; // animados são reescritos pelo próprio jogo
                NativeImage[] mips = (NativeImage[]) mipField.get(contents);
                int[][] orig = ORIGINAL.get(contents);
                if (orig == null) {
                    if (step == 0 && gold == null) continue;
                    orig = new int[mips.length][];
                    for (int i = 0; i < mips.length; i++) {
                        NativeImage img = mips[i];
                        int[] px = new int[img.getWidth() * img.getHeight()];
                        for (int y = 0; y < img.getHeight(); y++)
                            for (int x = 0; x < img.getWidth(); x++) px[y * img.getWidth() + x] = img.getPixelRGBA(x, y);
                        orig[i] = px;
                    }
                    ORIGINAL.put(contents, orig);
                }
                boolean useGold = gold != null && mips[0].getWidth() == 16 && mips[0].getHeight() == 16;
                float thr = 0.15F + 0.85F * ((path.hashCode() & 0x7fffffff) % 1000) / 1000.0F;
                for (int i = 0; i < mips.length; i++) {
                    NativeImage img = mips[i];
                    int w = img.getWidth(), h = img.getHeight();
                    for (int y = 0; y < h; y++)
                        for (int x = 0; x < w; x++) {
                            int p = useGold ? gold[((y << i) & 15) * 16 + ((x << i) & 15)] : orig[i][y * w + x];
                            if (inv > 0) p = invert(p, inv);
                            img.setPixelRGBA(x, y, level <= 0 || immune ? p : shade(p, level, thr));
                        }
                    img.upload(i, sprite.getX() >> i, sprite.getY() >> i, 0, 0, w, h, false, false, false, false);
                }
            }
        } catch (Throwable t) {
            mipFailed = true;
            com.mojang.logging.LogUtils.getLogger().error("Troca de texturas do atlas desativada por erro", t);
        }
    }

    private static final String[] INSULTS = {"LOSER", "GIVE UP", "SO SLOW", "PATHETIC", "NOBODY LIKES YOU", "WEAK", "TRASH", "YOU WILL FAIL",
            "SILLY HUMAN", "NOT GOOD ENOUGH", "BORING", "USELESS", "TRY HARDER", "I SEE YOU", "YOU CAN'T WIN", "SO CLUMSY"};

    /** Inventários e baús ficam "pichados" com xingamentos (em inglês, sem palavrão) enquanto o mundo está corrompido. */
    @SubscribeEvent public static void insults(net.minecraftforge.client.event.ContainerScreenEvent.Render.Background event) {
        if (step <= 0) return;
        net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen = event.getContainerScreen();
        net.minecraft.client.gui.GuiGraphics g = event.getGuiGraphics();
        net.minecraft.client.gui.Font font = Minecraft.getInstance().font;
        int left = screen.getGuiLeft(), top = screen.getGuiTop(), w = screen.getXSize(), h = screen.getYSize();
        int count = 6 + step / 2;
        for (int i = 0; i < count; i++) {
            long seed = (i + 1) * 2654435761L;
            float fx = ((seed >> 3) & 1023) / 1023.0F, fy = ((seed >> 13) & 1023) / 1023.0F, fr = ((seed >> 23) & 1023) / 1023.0F;
            g.pose().pushPose();
            g.pose().translate(left + 8 + fx * (w - 60), top + 6 + fy * (h - 20), 0.0F);
            g.pose().mulPose(Axis.ZP.rotationDegrees((fr - 0.5F) * 50.0F));
            float scale = 0.9F + fr * 0.9F;
            g.pose().scale(scale, scale, 1.0F);
            g.drawString(font, INSULTS[i % INSULTS.length], 0, 0, 0xAAAA0000, false);
            g.pose().popPose();
        }
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        set(0);
    }

    private static boolean affected(net.minecraft.world.entity.Entity e) {
        return step > 0 && e instanceof Mob && !(e instanceof StalkerEntity) && !(e instanceof ParasitePlayerEntity);
    }

    /** Deformação: magros, esticados e tortos (cada mob com seu jeito). */
    private static final java.util.ArrayDeque<Boolean> PUSHED = new java.util.ArrayDeque<>();

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void pre(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity e = event.getEntity();
        if (!affected(e)) { PUSHED.push(false); return; }
        float l = step / 20.0F;
        int id = e.getId();
        float r1 = ((id * 2654435761L) & 1023) / 1023.0F;
        float r2 = (((id + 7) * 2246822519L) & 1023) / 1023.0F;
        float r3 = (((id + 13) * 3266489917L) & 1023) / 1023.0F;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        float twitch = (float) Math.sin((e.tickCount + event.getPartialTick()) * 0.6D + id) * l * 2.0F;
        pose.mulPose(Axis.ZP.rotationDegrees(l * (r3 - 0.5F) * 36.0F + twitch));
        pose.scale(1.0F - l * (0.15F + 0.25F * r1), 1.0F + l * (0.05F + 0.25F * r2), 1.0F - l * (0.1F + 0.3F * r2));
        PUSHED.push(true);
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST, receiveCanceled = true)
    public static void post(RenderLivingEvent.Post<?, ?> event) {
        if (!PUSHED.isEmpty() && PUSHED.pop()) event.getPoseStack().popPose();
    }

    /** "Sons invertidos": ferido <-> ambiente <-> morte e tom grave. */
    @SubscribeEvent public static void sound(PlaySoundEvent event) {
        try { sound0(event); } catch (Throwable ignored) { }
    }

    private static void sound0(PlaySoundEvent event) {
        SoundInstance s = event.getSound();
        boolean terrorDim = DimensionFx.in("terror");
        if (s == null || (step < 6 && !terrorDim)) return;
        SoundSource src = s.getSource();
        if (!terrorDim && src != SoundSource.HOSTILE && src != SoundSource.NEUTRAL) return;
        if (src == SoundSource.MUSIC || src == SoundSource.MASTER || src == SoundSource.VOICE) return;
        ResourceLocation id = s.getLocation();
        if (!"minecraft".equals(id.getNamespace()) && !id.getPath().startsWith("entity.")) return;
        String p = id.getPath();
        String[] options = null;
        String base = null;
        if (p.endsWith(".hurt")) { base = p.substring(0, p.length() - 5); options = new String[]{".ambient", ".say", ".idle"}; }
        else if (p.endsWith(".ambient")) { base = p.substring(0, p.length() - 8); options = new String[]{".death", ".hurt"}; }
        else if (p.endsWith(".say")) { base = p.substring(0, p.length() - 4); options = new String[]{".death", ".hurt"}; }
        else if (p.endsWith(".idle")) { base = p.substring(0, p.length() - 5); options = new String[]{".death", ".hurt"}; }
        else if (p.endsWith(".death")) { base = p.substring(0, p.length() - 6); options = new String[]{".hurt"}; }
        ResourceLocation target = id;
        if (options != null) {
            for (String o : options) {
                ResourceLocation candidate = new ResourceLocation(id.getNamespace(), base + o);
                if (ForgeRegistries.SOUND_EVENTS.containsKey(candidate)) { target = candidate; break; }
            }
        }
        float pitch = Math.max(0.5F, s.getPitch() * (0.85F - 0.5F * Math.max(step, terrorDim ? 20 : 0) / 20.0F));
        event.setSound(new SimpleSoundInstance(target, src, s.getVolume(), pitch, RandomSource.create(), false, 0,
                SoundInstance.Attenuation.LINEAR, s.getX(), s.getY(), s.getZ(), false));
    }

    /** Camada preta translúcida desenhada sobre o modelo de qualquer mob. */
    public static class CorruptLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
        public CorruptLayer(RenderLayerParent<T, M> parent) { super(parent); }

        @Override public void render(PoseStack pose, MultiBufferSource buffer, int light, T entity, float limbSwing,
                                     float limbSwingAmount, float partial, float age, float headYaw, float headPitch) {
            if (!affected(entity) || entity.isInvisible()) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && entity.distanceToSqr(mc.player) > 2304.0D) return; // só até 48 blocos
            try {
            float alpha = Math.min(0.92F, step / 20.0F * 1.05F);
            VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucent(getTextureLocation(entity)));
            getParentModel().renderToBuffer(pose, vc, light, OverlayTexture.NO_OVERLAY, 0.0F, 0.0F, 0.0F, alpha);
            } catch (Throwable ignored) { }
        }
    }

    @Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ModBus {
        @SuppressWarnings({"unchecked", "rawtypes"})
        @SubscribeEvent public static void addLayers(EntityRenderersEvent.AddLayers event) {
            for (EntityType<?> type : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE) {
                try {
                    Object r = event.getRenderer((EntityType) type);
                    if (r instanceof LivingEntityRenderer lr) lr.addLayer(new CorruptLayer(lr));
                } catch (Throwable ignored) { }
            }
        }

        @SubscribeEvent public static void stitched(TextureStitchEvent.Post event) {
            if ((step > 0 || golden) && TextureAtlas.LOCATION_BLOCKS.equals(event.getAtlas().location())) applyAtlas(event.getAtlas());
        }
    }

    private ClientCorruption() { }
}
