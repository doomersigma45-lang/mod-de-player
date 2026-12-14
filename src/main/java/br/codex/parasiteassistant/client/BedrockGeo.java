package br.codex.parasiteassistant.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Carregador/renderizador mínimo de modelos Bedrock (.geo.json) com UV por face. Coordenadas em pixels; x espelhado, como no GeckoLib. */
public final class BedrockGeo {
    public static final class Bone {
        public final String name;
        float px, py, pz, rx, ry, rz;
        public float animX, animY, animZ;
        final List<Cube> cubes = new ArrayList<>();
        final List<Bone> children = new ArrayList<>();
        Bone(String name) { this.name = name; }
    }

    private static final class Cube {
        float x0, y0, z0, x1, y1, z1, px, py, pz, rx, ry, rz;
        final float[][] uv = new float[6][]; // N, S, +x(oeste no arquivo), -x(leste no arquivo), cima, baixo
    }

    private final List<Bone> roots = new ArrayList<>();
    private final Map<String, Bone> bones = new HashMap<>();
    private final float texW, texH;

    public Bone bone(String name) { return bones.get(name); }

    public BedrockGeo(ResourceLocation location) throws Exception {
        JsonObject root;
        try (var in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(location).open();
             var reader = new InputStreamReader(in)) {
            root = JsonParser.parseReader(reader).getAsJsonObject();
        }
        JsonObject geo = root.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        JsonObject desc = geo.getAsJsonObject("description");
        texW = desc.get("texture_width").getAsFloat();
        texH = desc.get("texture_height").getAsFloat();
        Map<String, String> parents = new HashMap<>();
        for (JsonElement be : geo.getAsJsonArray("bones")) {
            JsonObject bj = be.getAsJsonObject();
            Bone b = new Bone(bj.get("name").getAsString());
            float[] pv = arr(bj, "pivot");
            b.px = -pv[0]; b.py = pv[1]; b.pz = pv[2];
            float[] rot = arr(bj, "rotation");
            b.rx = (float) Math.toRadians(-rot[0]); b.ry = (float) Math.toRadians(-rot[1]); b.rz = (float) Math.toRadians(rot[2]);
            if (bj.has("cubes")) for (JsonElement ce : bj.getAsJsonArray("cubes")) b.cubes.add(cube(ce.getAsJsonObject()));
            bones.put(b.name, b);
            if (bj.has("parent")) parents.put(b.name, bj.get("parent").getAsString());
        }
        for (Bone b : bones.values()) {
            Bone parent = parents.containsKey(b.name) ? bones.get(parents.get(b.name)) : null;
            if (parent != null) parent.children.add(b); else roots.add(b);
        }
    }

    private static float[] arr(JsonObject o, String key) {
        float[] r = new float[3];
        if (o.has(key)) { JsonArray a = o.getAsJsonArray(key); for (int i = 0; i < 3; i++) r[i] = a.get(i).getAsFloat(); }
        return r;
    }

    private Cube cube(JsonObject j) {
        Cube c = new Cube();
        float[] o = arr(j, "origin"), s = arr(j, "size"), pv = arr(j, "pivot"), rot = arr(j, "rotation");
        c.x0 = -(o[0] + s[0]); c.x1 = -o[0];
        c.y0 = o[1]; c.y1 = o[1] + s[1];
        c.z0 = o[2]; c.z1 = o[2] + s[2];
        c.px = -pv[0]; c.py = pv[1]; c.pz = pv[2];
        c.rx = (float) Math.toRadians(-rot[0]); c.ry = (float) Math.toRadians(-rot[1]); c.rz = (float) Math.toRadians(rot[2]);
        JsonObject uv = j.getAsJsonObject("uv");
        String[] names = {"north", "south", "west", "east", "up", "down"}; // arquivo: oeste = +x interno, leste = -x interno
        for (int i = 0; i < 6; i++) {
            if (uv == null || !uv.has(names[i])) continue;
            JsonObject f = uv.getAsJsonObject(names[i]);
            JsonArray a = f.getAsJsonArray("uv"), sz = f.getAsJsonArray("uv_size");
            float u = a.get(0).getAsFloat(), v = a.get(1).getAsFloat();
            c.uv[i] = new float[]{u / texW, v / texH, (u + sz.get(0).getAsFloat()) / texW, (v + sz.get(1).getAsFloat()) / texH};
        }
        return c;
    }

    public void resetAnim() { for (Bone b : bones.values()) { b.animX = 0; b.animY = 0; b.animZ = 0; } }

    /** Desenha o modelo; {@code ps} já deve estar com escala 1/16 (unidades em pixels). */
    public void render(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        for (Bone root : roots) renderBone(root, ps, vc, light, overlay, r, g, b, a);
    }

    private void renderBone(Bone b, PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float bl, float a) {
        ps.pushPose();
        ps.translate(b.px, b.py, b.pz);
        float rz = b.rz + b.animZ, ry = b.ry + b.animY, rx = b.rx + b.animX;
        if (rz != 0) ps.mulPose(Axis.ZP.rotation(rz));
        if (ry != 0) ps.mulPose(Axis.YP.rotation(ry));
        if (rx != 0) ps.mulPose(Axis.XP.rotation(rx));
        ps.translate(-b.px, -b.py, -b.pz);
        for (Cube c : b.cubes) {
            ps.pushPose();
            ps.translate(c.px, c.py, c.pz);
            if (c.rz != 0) ps.mulPose(Axis.ZP.rotation(c.rz));
            if (c.ry != 0) ps.mulPose(Axis.YP.rotation(c.ry));
            if (c.rx != 0) ps.mulPose(Axis.XP.rotation(c.rx));
            ps.translate(-c.px, -c.py, -c.pz);
            emit(c, ps.last(), vc, light, overlay, r, g, bl, a);
            ps.popPose();
        }
        for (Bone child : b.children) renderBone(child, ps, vc, light, overlay, r, g, bl, a);
        ps.popPose();
    }

    private static void emit(Cube c, PoseStack.Pose pose, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        float x0 = c.x0, x1 = c.x1, y0 = c.y0, y1 = c.y1, z0 = c.z0, z1 = c.z1;
        // cantos: TL, TR, BR, BL, para cada face
        float[][][] f = {
                {{x1, y1, z0}, {x0, y1, z0}, {x0, y0, z0}, {x1, y0, z0}},
                {{x0, y1, z1}, {x1, y1, z1}, {x1, y0, z1}, {x0, y0, z1}},
                {{x1, y1, z1}, {x1, y1, z0}, {x1, y0, z0}, {x1, y0, z1}},
                {{x0, y1, z0}, {x0, y1, z1}, {x0, y0, z1}, {x0, y0, z0}},
                {{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}},
                {{x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}, {x0, y0, z0}}};
        float[][] n = {{0, 0, -1}, {0, 0, 1}, {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
        Matrix4f m = pose.pose();
        Matrix3f nm = pose.normal();
        for (int i = 0; i < 6; i++) {
            float[] uv = c.uv[i];
            if (uv == null) continue;
            float[][] us = {{uv[0], uv[1]}, {uv[2], uv[1]}, {uv[2], uv[3]}, {uv[0], uv[3]}};
            for (int k = 0; k < 4; k++) {
                vc.vertex(m, f[i][k][0], f[i][k][1], f[i][k][2]).color(r, g, b, a).uv(us[k][0], us[k][1])
                        .overlayCoords(overlay).uv2(light).normal(nm, n[i][0], n[i][1], n[i][2]).endVertex();
            }
        }
    }
}
