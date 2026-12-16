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
    /** Tecla K: chama o assistente (ele se teletransporta para perto do jogador). */
    public static final net.minecraft.client.KeyMapping CALL_KEY = new net.minecraft.client.KeyMapping(
            "key.parasiteassistant.call", com.mojang.blaze3d.platform.InputConstants.KEY_K, "key.categories.parasiteassistant");

    @SubscribeEvent public static void registerKeys(net.minecraftforge.client.event.RegisterKeyMappingsEvent event) {
        event.register(CALL_KEY);
    }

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

    @SubscribeEvent public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(StalkerModel.LAYER, StalkerModel::createBodyLayer);
        event.registerLayerDefinition(BlackHandRenderer.LAYER, BlackHandRenderer::createBodyLayer);
        event.registerLayerDefinition(SpiderStalkerModel.LAYER, SpiderStalkerModel::createBodyLayer);
    }

    @SubscribeEvent public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.PARASITE_PLAYER.get(), ParasitePlayerRenderer::new);
        event.registerEntityRenderer(ModEntities.STALKER.get(), StalkerRenderer::new);
        event.registerEntityRenderer(ModEntities.BLACK_HAND.get(), BlackHandRenderer::new);
        event.registerEntityRenderer(ModEntities.SPIDER_STALKER.get(), SpiderStalkerRenderer::new);
    }

    private static class ParasitePlayerRenderer extends HumanoidMobRenderer<ParasitePlayerEntity, PlayerModel<ParasitePlayerEntity>> {
        private static final ResourceLocation TEXTURE = new ResourceLocation(ParasiteAssistant.MODID, "textures/entity/parasite_player.png");
        ParasitePlayerRenderer(EntityRendererProvider.Context context) { super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
            addLayer(new FlowerLayer(this));
            addLayer(new HumanoidArmorLayer<>(this, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                    new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), context.getModelManager()));
        }
        private static final ResourceLocation NETHERITE_TEXTURE = new ResourceLocation(ParasiteAssistant.MODID, "textures/entity/parasite_player_netherite.png");
        @Override public ResourceLocation getTextureLocation(ParasitePlayerEntity entity) { return entity.isNetherite() ? NETHERITE_TEXTURE : TEXTURE; }

        /** Inclina o corpo ao nadar, como o jogador faz. */
        @Override protected void setupRotations(ParasitePlayerEntity entity, com.mojang.blaze3d.vertex.PoseStack pose, float bob, float yBodyRot, float partialTick) {
            super.setupRotations(entity, pose, bob, yBodyRot, partialTick);
            float swim = entity.getSwimAmount(partialTick);
            if (swim > 0.0F) {
                float target = entity.isInWater() ? -90.0F - entity.getXRot() : -90.0F;
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(net.minecraft.util.Mth.lerp(swim, 0.0F, target)));
                if (entity.isVisuallySwimming()) pose.translate(0.0F, -1.0F, 0.3F);
            }
        }

    }

    /** Mostra um dente-de-leão na mão direita quando ele oferece uma flor. */
    private static class FlowerLayer extends net.minecraft.client.renderer.entity.layers.RenderLayer<ParasitePlayerEntity, PlayerModel<ParasitePlayerEntity>> {
        private static final net.minecraft.world.item.ItemStack FLOWER = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DANDELION);

        FlowerLayer(net.minecraft.client.renderer.entity.RenderLayerParent<ParasitePlayerEntity, PlayerModel<ParasitePlayerEntity>> parent) { super(parent); }

        @Override public void render(com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffer, int light,
                                     ParasitePlayerEntity entity, float limbSwing, float limbSwingAmount, float partial, float age, float headYaw, float headPitch) {
            if (!entity.isShowingFlower()) return;
            pose.pushPose();
            getParentModel().translateToHand(net.minecraft.world.entity.HumanoidArm.RIGHT, pose);
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90.0F));
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0F));
            pose.translate(1.0F / 16.0F, 0.125F, -0.625F);
            Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(entity, FLOWER,
                    net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false, pose, buffer, light);
            pose.popPose();
        }
    }

    /** Renderizador do Stalker (modelo próprio, corpo magro e comprido). */
    private static class StalkerRenderer extends net.minecraft.client.renderer.entity.MobRenderer<br.codex.parasiteassistant.entity.StalkerEntity, StalkerModel> {
        private static final ResourceLocation TEXTURE = new ResourceLocation(ParasiteAssistant.MODID, "textures/entity/stalker.png");
        StalkerRenderer(EntityRendererProvider.Context context) {
            super(context, new StalkerModel(context.bakeLayer(StalkerModel.LAYER)), 0.5F);
        }
        @Override protected void setupRotations(br.codex.parasiteassistant.entity.StalkerEntity entity, com.mojang.blaze3d.vertex.PoseStack pose, float bob, float yBodyRot, float partial) {
            super.setupRotations(entity, pose, bob, yBodyRot, partial);
            if (entity.isDowned()) {
                pose.translate(0.0F, 0.3F, 0.0F);
                pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(90.0F));
            }
        }
        @Override protected void scale(br.codex.parasiteassistant.entity.StalkerEntity entity, com.mojang.blaze3d.vertex.PoseStack pose, float partial) {
            pose.scale(0.95F, 1.3F, 0.95F);
        }
        @Override public ResourceLocation getTextureLocation(br.codex.parasiteassistant.entity.StalkerEntity entity) { return TEXTURE; }
    }

    private static class SpiderStalkerRenderer extends net.minecraft.client.renderer.entity.MobRenderer<br.codex.parasiteassistant.entity.SpiderStalkerEntity, SpiderStalkerModel> {
        private static final ResourceLocation TEXTURE = new ResourceLocation(ParasiteAssistant.MODID, "textures/entity/spider_stalker.png");
        SpiderStalkerRenderer(EntityRendererProvider.Context context) {
            super(context, new SpiderStalkerModel(context.bakeLayer(SpiderStalkerModel.LAYER)), 1.0F);
        }
        @Override protected void setupRotations(br.codex.parasiteassistant.entity.SpiderStalkerEntity entity, com.mojang.blaze3d.vertex.PoseStack pose, float bob, float yBodyRot, float partial) {
            super.setupRotations(entity, pose, bob, yBodyRot, partial);
            if (entity.isDowned()) {
                pose.translate(0.0F, 0.6F, 0.0F);
                pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(90.0F));
            }
        }
        @Override protected void scale(br.codex.parasiteassistant.entity.SpiderStalkerEntity entity, com.mojang.blaze3d.vertex.PoseStack pose, float partial) {
            pose.scale(1.1F, 1.1F, 1.1F);
        }
        @Override public ResourceLocation getTextureLocation(br.codex.parasiteassistant.entity.SpiderStalkerEntity entity) { return TEXTURE; }
    }
}
