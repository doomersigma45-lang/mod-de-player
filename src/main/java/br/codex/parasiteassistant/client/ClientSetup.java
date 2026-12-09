package br.codex.parasiteassistant.client;

import br.codex.parasiteassistant.ParasiteAssistant;
import br.codex.parasiteassistant.entity.ModEntities;
import br.codex.parasiteassistant.entity.ParasitePlayerEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent public static void registerMoodOverlay(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("parasiteassistant_mood", ClientSetup::renderMood);
    }

    private static void renderMood(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) return;
        ParasitePlayerEntity assistant = minecraft.level.getEntitiesOfClass(ParasitePlayerEntity.class,
                minecraft.player.getBoundingBox().inflate(160.0D), mob -> mob.isOwnedBy(minecraft.player))
                .stream().findFirst().orElse(null);
        if (assistant == null) return;

        int mood = assistant.getMood();
        int color = mood <= -30 ? 0xFFFF5555 : mood < 20 ? 0xFFFFAA33 : mood >= 80 ? 0xFF55DD77 : 0xFF66BBFF;
        int x = screenWidth - 112;
        int y = screenHeight / 2 - 14;
        graphics.fill(x - 5, y - 4, x + 105, y + 28, 0xA0000000);
        graphics.drawString(minecraft.font, "parasite_player", x, y, 0xFFFFFFFF, true);
        graphics.drawString(minecraft.font, "Humor: " + mood, x, y + 10, color, true);
        graphics.fill(x, y + 21, x + 96, y + 26, 0xFF333333);
        int fill = Math.max(0, Math.min(96, (mood + 100) * 96 / 200));
        if (fill > 0) graphics.fill(x, y + 21, x + fill, y + 26, color);
    }

    @SubscribeEvent public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(br.codex.parasiteassistant.menu.ModMenus.PARASITE_INVENTORY.get(), ParasiteInventoryScreen::new));
    }

    @SubscribeEvent public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.PARASITE_PLAYER.get(), ParasitePlayerRenderer::new);
    }

    private static class ParasitePlayerRenderer extends HumanoidMobRenderer<ParasitePlayerEntity, PlayerModel<ParasitePlayerEntity>> {
        private static final ResourceLocation TEXTURE = new ResourceLocation(ParasiteAssistant.MODID, "textures/entity/parasite_player.png");
        ParasitePlayerRenderer(EntityRendererProvider.Context context) { super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
            addLayer(new HumanoidArmorLayer<>(this, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                    new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), context.getModelManager()));
        }
        @Override public ResourceLocation getTextureLocation(ParasitePlayerEntity entity) { return TEXTURE; }

    }
}

