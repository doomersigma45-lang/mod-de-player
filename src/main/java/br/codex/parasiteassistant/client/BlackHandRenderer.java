package br.codex.parasiteassistant.client;

import br.codex.parasiteassistant.ParasiteAssistant;
import br.codex.parasiteassistant.entity.BlackHandEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Mão preta: antebraço, palma e quatro dedos em garra. */
public class BlackHandRenderer extends EntityRenderer<BlackHandEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(ParasiteAssistant.MODID, "black_hand"), "main");
    private static final ResourceLocation TEXTURE = new ResourceLocation(ParasiteAssistant.MODID, "textures/entity/black_hand.png");
    private final ModelPart root;
    private final ModelPart[] fingers = new ModelPart[4];

    public BlackHandRenderer(EntityRendererProvider.Context context) {
        super(context);
        root = context.bakeLayer(LAYER);
        for (int i = 0; i < 4; i++) fingers[i] = root.getChild("f" + i);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p = mesh.getRoot();
        p.addOrReplaceChild("arm", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F), PartPose.ZERO);
        p.addOrReplaceChild("palm", CubeListBuilder.create().texOffs(0, 20).addBox(-2.5F, 12.0F, -1.0F, 5.0F, 3.0F, 2.0F), PartPose.ZERO);
        for (int i = 0; i < 4; i++) {
            p.addOrReplaceChild("f" + i, CubeListBuilder.create().texOffs(20, 20).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                    PartPose.offset(-1.9F + i * 1.27F, 15.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override public void render(BlackHandEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        float t = entity.tickCount + partial;
        float s = Math.min(1.0F, t / 15.0F);
        if (t > BlackHandEntity.LIFE - 10) s *= Math.max(0.0F, (BlackHandEntity.LIFE - t) / 10.0F);
        float curl = t > 15.0F ? 1.2F : 0.2F;
        for (int i = 0; i < 4; i++) fingers[i].xRot = curl + (float) Math.sin(t * 0.4F + i) * 0.1F;
        pose.pushPose();
        pose.translate(0.0D, -1.25D * (1.0F - s), 0.0D);
        pose.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        pose.mulPose(Axis.XP.rotationDegrees((float) Math.sin(t * 0.2F) * 6.0F));
        pose.scale(1.0F, 1.0F, 1.0F);
        root.render(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        pose.popPose();
    }

    @Override public ResourceLocation getTextureLocation(BlackHandEntity entity) { return TEXTURE; }
}
