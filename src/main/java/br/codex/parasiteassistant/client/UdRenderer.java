package br.codex.parasiteassistant.client;

import br.codex.parasiteassistant.ParasiteAssistant;
import br.codex.parasiteassistant.entity.dream.UnfortunateEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** Renderizador GeckoLib do Unfortunate Development (modelo, animações e texturas do mod Stalker Overhaul). */
public class UdRenderer extends GeoEntityRenderer<UnfortunateEntity> {
    private static final ResourceLocation EYES = new ResourceLocation(ParasiteAssistant.MODID, "textures/entity/unfortunate_development_eyes.png");

    public UdRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider.Context context) {
        super(context, new GeoModel<UnfortunateEntity>() {
            @Override public ResourceLocation getModelResource(UnfortunateEntity e) { return new ResourceLocation(ParasiteAssistant.MODID, "geo/unfortunate_development.geo.json"); }
            @Override public ResourceLocation getTextureResource(UnfortunateEntity e) { return new ResourceLocation(ParasiteAssistant.MODID, "textures/entity/unfortunate_development.png"); }
            @Override public ResourceLocation getAnimationResource(UnfortunateEntity e) { return new ResourceLocation(ParasiteAssistant.MODID, "animations/unfortunate_development.animation.json"); }
        });
        this.shadowRadius = 0.8F;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        addRenderLayer(new GeoRenderLayer<UnfortunateEntity>(this) {
            @Override public void render(PoseStack ps, UnfortunateEntity e, BakedGeoModel model, RenderType type, MultiBufferSource buf,
                                         VertexConsumer vc, float partial, int light, int overlay) {
                RenderType eyes = RenderType.eyes(EYES);
                getRenderer().reRender(model, ps, buf, e, eyes, buf.getBuffer(eyes), partial, 0xF000F0, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            }
        });
    }
}
