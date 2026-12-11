package br.codex.parasiteassistant.client;

import br.codex.parasiteassistant.ParasiteAssistant;
import br.codex.parasiteassistant.entity.ModItems;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalDouble;

/** Com a Bússola do Nether na mão, todos os detritos ancestrais por perto brilham (visíveis através dos blocos). */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID, value = Dist.CLIENT)
public final class CompassGlow {
    private static List<BlockPos> debris = new ArrayList<>();

    /** Linhas sem teste de profundidade, para o brilho aparecer através das paredes. */
    private static final class GlowType extends RenderType {
        private GlowType(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean a, boolean b, Runnable setup, Runnable clear) {
            super(name, format, mode, size, a, b, setup, clear);
        }

        static final RenderType LINES = RenderType.create("parasiteassistant_glow_lines", DefaultVertexFormat.POSITION_COLOR_NORMAL,
                VertexFormat.Mode.LINES, 256, false, false,
                RenderType.CompositeState.builder()
                        .setShaderState(RENDERTYPE_LINES_SHADER)
                        .setLineState(new LineStateShard(OptionalDouble.of(3.0D)))
                        .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setOutputState(ITEM_ENTITY_TARGET)
                        .setWriteMaskState(COLOR_DEPTH_WRITE)
                        .setDepthTestState(NO_DEPTH_TEST)
                        .setCullState(NO_CULL)
                        .createCompositeState(false));
    }

    private static boolean holdingCompass(Player player) {
        return player.getMainHandItem().is(ModItems.NETHER_COMPASS.get()) || player.getOffhandItem().is(ModItems.NETHER_COMPASS.get());
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !holdingCompass(mc.player)) { debris = new ArrayList<>(); return; }
        if (mc.player.tickCount % 20 != 0) return;
        debris = scan(mc.level, mc.player);
    }

    private static List<BlockPos> scan(Level level, Player player) {
        List<BlockPos> found = new ArrayList<>();
        int cx = player.blockPosition().getX() >> 4, cz = player.blockPosition().getZ() >> 4;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(cx + dx, cz + dz);
            if (chunk == null) continue;
            LevelChunkSection[] sections = chunk.getSections();
            for (int i = 0; i < sections.length; i++) {
                LevelChunkSection section = sections[i];
                if (section.hasOnlyAir() || !section.maybeHas(s -> s.is(Blocks.ANCIENT_DEBRIS))) continue;
                int baseX = (cx + dx) << 4, baseY = (chunk.getMinSection() + i) << 4, baseZ = (cz + dz) << 4;
                for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) {
                    if (section.getBlockState(x, y, z).is(Blocks.ANCIENT_DEBRIS)) found.add(new BlockPos(baseX + x, baseY + y, baseZ + z));
                }
            }
        }
        found.sort(Comparator.comparingDouble(p -> p.distSqr(player.blockPosition())));
        return found.size() > 80 ? new ArrayList<>(found.subList(0, 80)) : found;
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || debris.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !holdingCompass(mc.player)) return;
        PoseStack pose = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(GlowType.LINES);
        float pulse = 0.65F + 0.35F * (float) Math.sin((mc.player.tickCount + event.getPartialTick()) * 0.2F);
        for (BlockPos p : debris) {
            pose.pushPose();
            pose.translate(p.getX() - cam.x, p.getY() - cam.y, p.getZ() - cam.z);
            AABB box = new AABB(0, 0, 0, 1, 1, 1);
            LevelRenderer.renderLineBox(pose, lines, box.inflate(0.01D), 1.0F, 0.62F, 0.12F, pulse);
            LevelRenderer.renderLineBox(pose, lines, box.inflate(0.07D), 1.0F, 0.85F, 0.35F, 0.35F * pulse);
            pose.popPose();
        }
        buffers.endBatch(GlowType.LINES);
    }

    private CompassGlow() { }
}
