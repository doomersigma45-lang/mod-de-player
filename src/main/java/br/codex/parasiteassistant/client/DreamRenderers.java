package br.codex.parasiteassistant.client;

import br.codex.parasiteassistant.ParasiteAssistant;
import br.codex.parasiteassistant.entity.ModEntities;
import br.codex.parasiteassistant.entity.dream.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.EndermanModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Modelos e renderizadores dos mobs únicos das dimensões. */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class DreamRenderers {
    private static ResourceLocation tex(String name) { return new ResourceLocation(ParasiteAssistant.MODID, "textures/entity/" + name + ".png"); }
    private static ModelLayerLocation layer(String name) { return new ModelLayerLocation(new ResourceLocation(ParasiteAssistant.MODID, name), "main"); }

    static final ModelLayerLocation EYE = layer("eye"), RAKE = layer("rake"), HERO = layer("herobrine");

    @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(EYE, DreamRenderers::eyeLayer);
        e.registerLayerDefinition(RAKE, DreamRenderers::rakeLayer);
        e.registerLayerDefinition(HERO, () -> LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 32));
    }

    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.DREAM_MAN.get(), DreamManRenderer::new);
        e.registerEntityRenderer(ModEntities.EYE.get(), EyeRenderer::new);
        e.registerEntityRenderer(ModEntities.SLENDERMAN.get(), SlenderRenderer::new);
        e.registerEntityRenderer(ModEntities.RAKE.get(), RakeRenderer::new);
        e.registerEntityRenderer(ModEntities.HEROBRINE.get(), HeroRenderer::new);
        e.registerEntityRenderer(ModEntities.UNFORTUNATE_DEVELOPMENT.get(), UdRenderer::new);
    }

    // ---------------------------------------------------------------- Dream man (de quatro)
    static class CrawlModel extends PlayerModel<DreamManEntity> {
        CrawlModel(ModelPart root) { super(root, false); }

        @Override public void setupAnim(DreamManEntity e, float swing, float amount, float age, float yaw, float pitch) {
            super.setupAnim(e, swing, amount, age, yaw, pitch);
            float s = Mth.cos(swing * 0.9F) * 0.8F * amount;
            rightArm.xRot = 1.4F + s; leftArm.xRot = 1.4F - s;
            rightLeg.xRot = 1.4F - s; leftLeg.xRot = 1.4F + s;
            rightArm.yRot = 0; leftArm.yRot = 0; rightArm.zRot = 0; leftArm.zRot = 0;
            head.xRot += 1.2F;
            hat.copyFrom(head);
            leftSleeve.copyFrom(leftArm); rightSleeve.copyFrom(rightArm);
            leftPants.copyFrom(leftLeg); rightPants.copyFrom(rightLeg);
            jacket.copyFrom(body);
        }
    }

    static class DreamManRenderer extends MobRenderer<DreamManEntity, CrawlModel> {
        DreamManRenderer(EntityRendererProvider.Context c) { super(c, new CrawlModel(c.bakeLayer(ModelLayers.PLAYER)), 0.5F); }

        @Override protected void setupRotations(DreamManEntity e, PoseStack ps, float bob, float yBodyRot, float partial) {
            super.setupRotations(e, ps, bob, yBodyRot, partial);
            ps.translate(0.0D, 0.7D, 0.0D);
            ps.mulPose(Axis.XP.rotationDegrees(80.0F));
            ps.translate(0.0D, -0.7D, 0.0D);
        }

        @Override public ResourceLocation getTextureLocation(DreamManEntity e) { return tex("dream_man"); }
    }

    // ---------------------------------------------------------------- Eye (cubo flutuante)
    static LayerDefinition eyeLayer() {
        MeshDefinition m = new MeshDefinition();
        m.getRoot().addOrReplaceChild("eye", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, -8.0F, -8.0F, 16.0F, 16.0F, 16.0F), PartPose.offset(0.0F, 16.0F, 0.0F));
        return LayerDefinition.create(m, 128, 128);
    }

    static class EyeModel extends EntityModel<EyeEntity> {
        private final ModelPart eye;
        EyeModel(ModelPart root) { eye = root.getChild("eye"); }

        @Override public void setupAnim(EyeEntity e, float swing, float amount, float age, float yaw, float pitch) {
            eye.yRot = yaw * ((float) Math.PI / 180.0F);
            eye.xRot = pitch * ((float) Math.PI / 180.0F);
        }

        @Override public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
            eye.render(ps, vc, light, overlay, r, g, b, a);
        }
    }

    static class EyeRenderer extends MobRenderer<EyeEntity, EyeModel> {
        EyeRenderer(EntityRendererProvider.Context c) { super(c, new EyeModel(c.bakeLayer(EYE)), 0.0F); }
        @Override public ResourceLocation getTextureLocation(EyeEntity e) { return tex("eye"); }
    }

    // ---------------------------------------------------------------- Slenderman (base de enderman)
    static class SlenderRenderer extends MobRenderer<SlenderEntity, EndermanModel<SlenderEntity>> {
        SlenderRenderer(EntityRendererProvider.Context c) {
            super(c, new EndermanModel<>(c.bakeLayer(ModelLayers.ENDERMAN)), 0.5F);
            addLayer(new EyesLayer<SlenderEntity, EndermanModel<SlenderEntity>>(this) {
                @Override public RenderType renderType() { return RenderType.eyes(tex("slenderman_eyes")); }
            });
        }

        @Override public void render(SlenderEntity e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
            model.creepy = e.isAngry();
            super.render(e, yaw, partial, ps, buf, light);
        }

        @Override public ResourceLocation getTextureLocation(SlenderEntity e) { return tex("slenderman"); }
    }

    // ---------------------------------------------------------------- The Rake (modelo do CreepyPastaCraft)
    static LayerDefinition rakeLayer() {
        MeshDefinition m = new MeshDefinition();
        PartDefinition r = m.getRoot();
        r.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(-3.0F, -5.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offset(0.0F, 9.0F, -6.0F));
        r.addOrReplaceChild("body", CubeListBuilder.create().texOffs(15, 16).mirror().addBox(-4.0F, 0.0F, -2.0F, 8.0F, 11.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 9.0F, -5.0F, 1.204277F, 0.0F, 0.0F));
        r.addOrReplaceChild("rightarm", CubeListBuilder.create().texOffs(40, 16).mirror().addBox(-2.0F, -1.0F, -1.0F, 2.0F, 15.0F, 2.0F), PartPose.offset(-4.0F, 10.0F, -5.0F));
        r.addOrReplaceChild("leftarm", CubeListBuilder.create().texOffs(40, 16).mirror().addBox(0.0F, -1.0F, -1.0F, 2.0F, 15.0F, 2.0F), PartPose.offset(4.0F, 10.0F, -5.0F));
        r.addOrReplaceChild("rightleg", CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offset(-3.0F, 14.0F, 4.0F));
        r.addOrReplaceChild("leftleg", CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offset(3.0F, 14.0F, 4.0F));
        return LayerDefinition.create(m, 64, 64);
    }

    static class RakeModel extends EntityModel<RakeEntity> {
        private final ModelPart head, body, rightArm, leftArm, rightLeg, leftLeg;
        RakeModel(ModelPart root) {
            head = root.getChild("head"); body = root.getChild("body");
            rightArm = root.getChild("rightarm"); leftArm = root.getChild("leftarm");
            rightLeg = root.getChild("rightleg"); leftLeg = root.getChild("leftleg");
        }

        @Override public void setupAnim(RakeEntity e, float swing, float amount, float age, float yaw, float pitch) {
            head.yRot = yaw * ((float) Math.PI / 180.0F);
            head.xRot = pitch * ((float) Math.PI / 180.0F);
            rightArm.xRot = Mth.cos(swing * 0.6662F) * 1.4F * amount;
            leftArm.xRot = Mth.cos(swing * 0.6662F + (float) Math.PI) * 1.4F * amount;
            rightLeg.xRot = Mth.cos(swing * 0.6662F + (float) Math.PI) * 1.4F * amount;
            leftLeg.xRot = Mth.cos(swing * 0.6662F) * 1.4F * amount;
        }

        @Override public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
            for (ModelPart p : new ModelPart[]{head, body, rightArm, leftArm, rightLeg, leftLeg}) p.render(ps, vc, light, overlay, r, g, b, a);
        }
    }

    static class RakeRenderer extends MobRenderer<RakeEntity, RakeModel> {
        RakeRenderer(EntityRendererProvider.Context c) { super(c, new RakeModel(c.bakeLayer(RAKE)), 0.4F); }

        @Override protected void setupRotations(RakeEntity e, PoseStack ps, float bob, float yBodyRot, float partial) {
            super.setupRotations(e, ps, bob, yBodyRot, partial);
            if (e.getPose() == Pose.SWIMMING) ps.scale(1.0F, 0.5F, 1.0F);
        }

        @Override public ResourceLocation getTextureLocation(RakeEntity e) { return tex("rake"); }
    }

    // ---------------------------------------------------------------- Herobrine
    static class HeroRenderer extends HumanoidMobRenderer<HerobrineEntity, HumanoidModel<HerobrineEntity>> {
        HeroRenderer(EntityRendererProvider.Context c) { super(c, new HumanoidModel<>(c.bakeLayer(HERO)), 0.5F); }
        @Override public ResourceLocation getTextureLocation(HerobrineEntity e) { return tex("herobrine"); }
    }

    // ---------------------------------------------------------------- Unfortunate Development (modelo geo do Stalker Overhaul)
    static class UdRenderer extends EntityRenderer<UnfortunateEntity> {
        private static final ResourceLocation GEO = new ResourceLocation(ParasiteAssistant.MODID, "geo/unfortunate_development.geo.json");
        private BedrockGeo geo;
        private boolean failed;

        UdRenderer(EntityRendererProvider.Context c) { super(c); this.shadowRadius = 0.8F; }

        @Override public void render(UnfortunateEntity e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
            if (failed) return;
            if (geo == null) {
                try { geo = new BedrockGeo(GEO); }
                catch (Throwable t) { failed = true; com.mojang.logging.LogUtils.getLogger().error("Falha ao carregar o modelo do Unfortunate Development", t); return; }
            }
            float body = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
            float swing = e.walkAnimation.position(partial), amount = Math.min(1.0F, e.walkAnimation.speed(partial));
            geo.resetAnim();
            float s = Mth.cos(swing * 0.6662F) * 0.9F * amount;
            animate("upperleftleg", s); animate("upperrightleg", -s);
            animate("leftupperarm", -s * 0.6F); animate("rightupperarm", s * 0.6F);
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(180.0F - body));
            ps.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);
            int overlay = LivingEntityRenderer.getOverlayCoords(e, 0.0F);
            geo.render(ps, buf.getBuffer(RenderType.entityCutoutNoCull(tex("unfortunate_development"))), light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
            geo.render(ps, buf.getBuffer(RenderType.eyes(tex("unfortunate_development_eyes"))), 0xF000F0, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            geo.render(ps, buf.getBuffer(RenderType.eyes(tex("unfortunate_development_glowmask"))), 0xF000F0, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            ps.popPose();
            super.render(e, yaw, partial, ps, buf, light);
        }

        private void animate(String bone, float z) {
            BedrockGeo.Bone b = geo.bone(bone);
            if (b != null) b.animZ = z;
        }

        @Override public ResourceLocation getTextureLocation(UnfortunateEntity e) { return tex("unfortunate_development"); }
    }

    private DreamRenderers() { }
}
