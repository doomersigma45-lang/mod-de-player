package br.codex.parasiteassistant.client;

import br.codex.parasiteassistant.ParasiteAssistant;
import br.codex.parasiteassistant.entity.SpiderStalkerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Metade de cima igual à do Stalker; cintura e pernas de aranha (tórax, abdômen e 8 patas). */
public class SpiderStalkerModel extends EntityModel<SpiderStalkerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(ParasiteAssistant.MODID, "spider_stalker"), "main");
    private static final float[] LEG_Y = {0.7854F, -0.7854F, 0.3927F, -0.3927F, -0.3927F, 0.3927F, -0.7854F, 0.7854F};
    private static final float[] LEG_Z = {-0.7854F, 0.7854F, -0.5812F, 0.5812F, -0.5812F, 0.5812F, -0.7854F, 0.7854F};

    private final ModelPart root, body, head, jaw, rightArm, rightForearm, leftArm, leftForearm;
    private final ModelPart[] legs = new ModelPart[8];

    public SpiderStalkerModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = root.getChild("head");
        jaw = head.getChild("jaw");
        rightArm = root.getChild("right_arm");
        rightForearm = rightArm.getChild("forearm");
        leftArm = root.getChild("left_arm");
        leftForearm = leftArm.getChild("forearm");
        for (int i = 0; i < 8; i++) legs[i] = root.getChild("leg" + i);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        r.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition h = r.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8)
                .texOffs(22, 32).addBox(-3.0F, -3.5F, -6.0F, 6, 3, 2)
                .texOffs(56, 0).addBox(-2.5F, -0.5F, -5.5F, 1, 1, 1)
                .texOffs(56, 0).addBox(-0.5F, -0.5F, -5.5F, 1, 1, 1)
                .texOffs(56, 0).addBox(1.5F, -0.5F, -5.5F, 1, 1, 1), PartPose.offset(0.0F, 0.0F, 0.0F));
        h.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 32).addBox(-3.5F, 0.0F, -5.0F, 7, 2, 5)
                .texOffs(56, 0).addBox(-3.0F, -1.0F, -5.0F, 1, 1, 1)
                .texOffs(56, 0).addBox(-1.0F, -1.0F, -5.0F, 1, 1, 1)
                .texOffs(56, 0).addBox(1.0F, -1.0F, -5.0F, 1, 1, 1)
                .texOffs(56, 0).addBox(2.0F, -1.0F, -5.0F, 1, 1, 1), PartPose.offset(0.0F, -0.5F, -1.0F));
        StalkerModel.arm(r, "right_arm", -5.0F, 40, 16, 40, 26);
        StalkerModel.arm(r, "left_arm", 5.0F, 40, 40, 40, 50);
        // cintura de aranha: tórax debaixo do tronco e abdômen atrás
        r.addOrReplaceChild("thorax", CubeListBuilder.create().texOffs(64, 24).addBox(-4.0F, -3.0F, -4.0F, 8, 6, 8), PartPose.offset(0.0F, 15.0F, 0.0F));
        r.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(64, 0).addBox(-5.0F, -4.0F, -6.0F, 10, 8, 12), PartPose.offset(0.0F, 15.0F, 9.0F));
        float[] z = {2.0F, 2.0F, 1.0F, 1.0F, 0.0F, 0.0F, -1.0F, -1.0F};
        for (int i = 0; i < 8; i++) {
            boolean right = i % 2 == 0;
            CubeListBuilder c = CubeListBuilder.create().texOffs(64, 42)
                    .addBox(right ? -15.0F : -1.0F, -1.0F, -1.0F, 16, 2, 2);
            r.addOrReplaceChild("leg" + i, c, PartPose.offset(right ? -4.0F : 4.0F, 15.0F, z[i]));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override public void setupAnim(SpiderStalkerEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD + 0.2F;
        body.xRot = 0.15F;
        boolean aggressive = entity.isAggressive();
        float swing = Mth.cos(limbSwing * 0.6662F) * 0.9F * limbSwingAmount;
        float idle = Mth.sin(ageInTicks * 0.05F) * 0.04F;
        float armBase = aggressive ? -1.2F : 0.15F;
        rightArm.xRot = armBase - swing + idle;
        leftArm.xRot = armBase + swing - idle;
        rightArm.zRot = 0.18F;
        leftArm.zRot = -0.12F;
        rightForearm.xRot = -0.8F; rightForearm.yRot = 0.5F; rightForearm.zRot = 0.2F;
        leftForearm.xRot = -0.55F; leftForearm.yRot = -0.6F; leftForearm.zRot = -0.25F;
        jaw.xRot = aggressive ? 0.7F + Mth.sin(ageInTicks * 0.6F) * 0.15F : 0.15F + Mth.sin(ageInTicks * 0.08F) * 0.05F;

        // patas de aranha (mesma animação do aranha vanilla)
        for (int i = 0; i < 8; i++) {
            float phase = (i / 2) * (float) Math.PI / 2.0F * -1.0F + (i % 2 == 0 ? 0.0F : (float) Math.PI);
            float yAdd = -(Mth.cos(limbSwing * 1.3324F + phase) * 0.4F) * limbSwingAmount;
            float zAdd = Math.abs(Mth.sin(limbSwing * 0.6662F + phase) * 0.4F) * limbSwingAmount;
            legs[i].yRot = LEG_Y[i] + yAdd * (i % 2 == 0 ? 1 : -1);
            legs[i].zRot = LEG_Z[i] + zAdd * (i % 2 == 0 ? -1 : 1);
        }
    }

    @Override public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
