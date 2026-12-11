package br.codex.parasiteassistant.client;

import br.codex.parasiteassistant.ParasiteAssistant;
import br.codex.parasiteassistant.entity.StalkerEntity;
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

/** Modelo do Stalker: corpo magro, braços e pernas finos e retorcidos, e boca grande com dentes como peças do corpo. */
public class StalkerModel extends EntityModel<StalkerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(ParasiteAssistant.MODID, "stalker"), "main");

    private final ModelPart root, body, head, jaw, rightArm, rightForearm, leftArm, leftForearm, rightLeg, rightShin, leftLeg, leftShin;

    public StalkerModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = root.getChild("head");
        jaw = head.getChild("jaw");
        rightArm = root.getChild("right_arm");
        rightForearm = rightArm.getChild("forearm");
        leftArm = root.getChild("left_arm");
        leftForearm = leftArm.getChild("forearm");
        rightLeg = root.getChild("right_leg");
        rightShin = rightLeg.getChild("shin");
        leftLeg = root.getChild("left_leg");
        leftShin = leftLeg.getChild("shin");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();

        r.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4), PartPose.offset(0.0F, -3.0F, 0.0F));

        // cabeça com o olho na textura; a boca é feita de peças (caixa superior, dentes e mandíbula móvel)
        PartDefinition h = r.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8)
                .texOffs(22, 32).addBox(-3.0F, -3.5F, -6.0F, 6, 3, 2)
                .texOffs(56, 0).addBox(-2.5F, -0.5F, -5.5F, 1, 1, 1)
                .texOffs(56, 0).addBox(-0.5F, -0.5F, -5.5F, 1, 1, 1)
                .texOffs(56, 0).addBox(1.5F, -0.5F, -5.5F, 1, 1, 1), PartPose.offset(0.0F, -3.0F, 0.0F));
        h.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 32).addBox(-3.5F, 0.0F, -5.0F, 7, 2, 5)
                .texOffs(56, 0).addBox(-3.0F, -1.0F, -5.0F, 1, 1, 1)
                .texOffs(56, 0).addBox(-1.0F, -1.0F, -5.0F, 1, 1, 1)
                .texOffs(56, 0).addBox(1.0F, -1.0F, -5.0F, 1, 1, 1)
                .texOffs(56, 0).addBox(2.0F, -1.0F, -5.0F, 1, 1, 1), PartPose.offset(0.0F, -0.5F, -1.0F));

        arm(r, "right_arm", -5.0F, 40, 16, 40, 26);
        arm(r, "left_arm", 5.0F, 40, 40, 40, 50);
        leg(r, "right_leg", -2.0F, 0, 16, 0, 26);
        leg(r, "left_leg", 2.0F, 0, 40, 0, 50);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void arm(PartDefinition root, String name, float x, int u1, int v1, int u2, int v2) {
        PartDefinition a = root.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u1, v1).addBox(-1.0F, 0.0F, -1.0F, 2, 8, 2), PartPose.offset(x, -2.0F, 0.0F));
        PartDefinition f = a.addOrReplaceChild("forearm", CubeListBuilder.create().texOffs(u2, v2).addBox(-1.0F, 0.0F, -1.0F, 2, 9, 2), PartPose.offset(0.0F, 8.0F, 0.0F));
        f.addOrReplaceChild("claws", CubeListBuilder.create().texOffs(48, 16).addBox(-1.0F, 0.0F, -1.0F, 1, 4, 1)
                .texOffs(48, 16).addBox(0.0F, 0.0F, -1.0F, 1, 4, 1)
                .texOffs(48, 16).addBox(-0.5F, 0.0F, 0.0F, 1, 4, 1), PartPose.offset(0.0F, 9.0F, 0.0F));
    }

    private static void leg(PartDefinition root, String name, float x, int u1, int v1, int u2, int v2) {
        PartDefinition l = root.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u1, v1).addBox(-1.0F, 0.0F, -1.0F, 2, 6, 2), PartPose.offset(x, 9.0F, 0.0F));
        PartDefinition s = l.addOrReplaceChild("shin", CubeListBuilder.create().texOffs(u2, v2).addBox(-1.0F, 0.0F, -1.0F, 2, 8, 2), PartPose.offset(0.0F, 6.0F, 0.0F));
        s.addOrReplaceChild("foot", CubeListBuilder.create().texOffs(22, 38).addBox(-1.0F, 7.0F, -3.0F, 2, 1, 4), PartPose.ZERO);
    }

    @Override public void setupAnim(StalkerEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD + 0.25F;
        body.xRot = 0.2F;
        boolean aggressive = entity.isAggressive();
        float swing = Mth.cos(limbSwing * 0.6662F) * 1.3F * limbSwingAmount;
        float idle = Mth.sin(ageInTicks * 0.05F) * 0.04F;

        // braços longos e retorcidos (o antebraço dobra e gira)
        float armBase = aggressive ? -1.2F : 0.15F;
        rightArm.xRot = armBase - swing + idle;
        leftArm.xRot = armBase + swing - idle;
        rightArm.zRot = 0.18F;
        leftArm.zRot = -0.12F;
        rightForearm.xRot = -0.8F;
        rightForearm.yRot = 0.5F;
        rightForearm.zRot = 0.2F;
        leftForearm.xRot = -0.55F;
        leftForearm.yRot = -0.6F;
        leftForearm.zRot = -0.25F;

        // pernas finas com o joelho para trás (retorcidas)
        rightLeg.xRot = swing;
        leftLeg.xRot = -swing;
        rightLeg.yRot = 0.12F;
        leftLeg.yRot = -0.2F;
        rightShin.xRot = 0.7F;
        leftShin.xRot = 0.55F;
        leftShin.zRot = 0.1F;

        // mandíbula: abre mais quando está atacando
        jaw.xRot = aggressive ? 0.7F + Mth.sin(ageInTicks * 0.6F) * 0.15F : 0.15F + Mth.sin(ageInTicks * 0.08F) * 0.05F;
    }

    @Override public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
