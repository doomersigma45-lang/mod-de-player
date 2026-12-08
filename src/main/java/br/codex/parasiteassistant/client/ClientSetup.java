package br.codex.parasiteassistant.client;

import br.codex.parasiteassistant.ParasiteAssistant;
import br.codex.parasiteassistant.entity.ModEntities;
import br.codex.parasiteassistant.entity.ParasitePlayerEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.PARASITE_PLAYER.get(), ParasitePlayerRenderer::new);
    }

    private static class ParasitePlayerRenderer extends HumanoidMobRenderer<ParasitePlayerEntity, PlayerModel<ParasitePlayerEntity>> {
        private static final ResourceLocation TEXTURE = new ResourceLocation(ParasiteAssistant.MODID, "textures/entity/parasite_player.png");
        ParasitePlayerRenderer(EntityRendererProvider.Context context) { super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F); }
        @Override public ResourceLocation getTextureLocation(ParasitePlayerEntity entity) { return TEXTURE; }
    }
}

