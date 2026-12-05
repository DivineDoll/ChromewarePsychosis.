package com.divinedoll.psychosis.client;

import com.divinedoll.psychosis.PsychosisAddon;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.io.DataInputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Capri flotando detras del jugador que tiene el chip: modelo articulado con animaciones
 * (reposo flotando, caminar, correr, en el aire), halo morado y astillas rojas, negras y verdes.
 */
final class CapriFloat {
    private static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath(PsychosisAddon.MODID, "textures/entity/capri.png");
    private static final ResourceLocation MESH = ResourceLocation.fromNamespaceAndPath(PsychosisAddon.MODID, "capri.mesh");
    private static final float SCALE = 0.85f;

    // Partes (orden del modelo) y su articulacion en bloques (px/16), con padre (-1 = raiz)
    private static final int TORSO = 0, ARM_L = 1, FORE_L = 2, HAND_L = 3, THIGH_L = 4, SHIN_L = 5, FOOT_L = 6,
            ARM_R = 7, FORE_R = 8, HAND_R = 9, THIGH_R = 10, SHIN_R = 11, FOOT_R = 12, HEAD = 13;
    private static final int N = 14;
    private static final int[] PARENT = {-1, TORSO, ARM_L, FORE_L, TORSO, THIGH_L, SHIN_L, TORSO, ARM_R, FORE_R, TORSO, THIGH_R, SHIN_R, TORSO};
    private static final float[][] JOINT = {
            {0, 15.3f, 0}, {1.963f, 20.478f, 0.523f}, {6.073f, 20.478f, 0.523f}, {10.801f, 20.478f, 0.523f},
            {0.962f, 15.282f, 0}, {1.048f, 11.024f, 0}, {1.048f, 4.023f, -0.07f},
            {-1.963f, 20.478f, 0.523f}, {-5.996f, 20.478f, 0.523f}, {-11.08f, 20.478f, 0.523f},
            {-1.231f, 15.282f, 0}, {-1.335f, 10.095f, 0}, {-1.335f, 3.424f, -0.067f}, {0, 21.402f, 0.869f}};

    /** Estado de animacion por jugador. */
    private static final class State {
        Vec3 pos;
        float lastTime = -1f, phase, walk, run, air, speed;
    }
    private static final Map<Integer, State> STATES = new HashMap<>();

    private static float[][] parts;   // por parte: x y z u v por vertice
    private static boolean failed;

    private static void load() {
        if (parts != null || failed) return;
        try (var in = new DataInputStream(Minecraft.getInstance().getResourceManager().open(MESH))) {
            int n = in.readInt();
            List<List<Float>> lists = new ArrayList<>();
            for (int i = 0; i < N; i++) lists.add(new ArrayList<>());
            for (int i = 0; i < n; i++) {
                float x = in.readFloat(), y = in.readFloat(), z = in.readFloat(), u = in.readFloat(), v = in.readFloat();
                int p = Mth.clamp((int) in.readFloat(), 0, N - 1);
                List<Float> l = lists.get(p);
                l.add(x * 1f); l.add(y); l.add(z); l.add(u); l.add(v);
            }
            float[][] r = new float[N][];
            for (int i = 0; i < N; i++) {
                List<Float> l = lists.get(i);
                r[i] = new float[l.size()];
                for (int k = 0; k < r[i].length; k++) r[i][k] = l.get(k);
            }
            parts = r;
        } catch (Exception ex) {
            failed = true;
        }
    }

    static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        boolean any = false;
        for (AbstractClientPlayer p : mc.level.players()) if (ClientChip.installed(p.getId())) { any = true; break; }
        if (!any) return;
        load();
        if (parts == null) return;

        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = e.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        float time = mc.level.getGameTime() + pt;

        for (AbstractClientPlayer p : mc.level.players()) {
            if (!ClientChip.installed(p.getId())) continue;
            float app = ClientChip.appear(p.getId());
            if (app <= 0f) continue;

            State st = STATES.computeIfAbsent(p.getId(), k -> new State());
            float yaw = Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot);
            double px = Mth.lerp(pt, p.xo, p.getX()), py = Mth.lerp(pt, p.yo, p.getY()), pz = Mth.lerp(pt, p.zo, p.getZ());
            double rad = Math.toRadians(yaw);
            Vec3 target = new Vec3(px + Math.sin(rad) * 1.5, py + 0.35 + Math.sin(time * 0.07) * 0.1, pz - Math.cos(rad) * 1.5);
            if (st.pos == null || st.pos.distanceToSqr(target) > 64) st.pos = target;
            Vec3 before = st.pos;
            st.pos = st.pos.add(target.subtract(st.pos).scale(0.14));

            // velocidad de Capri (para elegir la animacion) y mezcla suave entre estados
            float dt = st.lastTime < 0f ? 0f : Mth.clamp(time - st.lastTime, 0f, 4f);
            st.lastTime = time;
            float v = (float) Math.hypot(st.pos.x - before.x, st.pos.z - before.z);
            if (dt > 0f) v /= dt;
            st.speed += (v - st.speed) * 0.2f;
            float wantWalk = Mth.clamp(st.speed / 0.08f, 0f, 1f);
            float wantRun = Mth.clamp((st.speed - 0.16f) / 0.12f, 0f, 1f);
            float wantAir = p.onGround() ? 0f : 1f;
            st.walk += (wantWalk - st.walk) * 0.15f;
            st.run += (wantRun - st.run) * 0.15f;
            st.air += (wantAir - st.air) * 0.12f;
            st.phase += dt * (0.18f + st.speed * 2.6f);

            float[][] ang = pose(st, time);

            PoseStack ps = e.getPoseStack();
            ps.pushPose();
            ps.translate(st.pos.x - cam.x, st.pos.y - cam.y, st.pos.z - cam.z);
            ps.mulPose(Axis.YP.rotationDegrees(-yaw + Mth.sin(time * 0.05f) * 6f));
            float s = SCALE * (0.4f + 0.6f * app);
            ps.scale(s, s, s);
            // halo morado detras y despues el modelo
            ps.pushPose();
            ps.translate(0, 1.0, 0.05);
            ps.scale(1.06f, 1.04f, 1.2f);
            ps.translate(0, -1.0, 0);
            drawModel(ps, buffers, ang, app * 0.4f, 0.6f, 0.25f, 1f);
            ps.popPose();
            drawModel(ps, buffers, ang, app, 1f, 1f, 1f);
            ps.popPose();

            drawBolts(e.getPoseStack(), buffers, st.pos.add(0, 0.8 * SCALE, 0).subtract(cam), p.getId(), time, app);
        }
        buffers.endBatch(RenderType.entityTranslucentEmissive(TEX));
        buffers.endBatch(RenderType.debugQuads());
    }

    /**
     * Angulos [parte][rx, ry, rz] en grados. Reposo: flotando con brazos caidos y piernas colgando.
     * Caminar: piernas y brazos opuestos. Correr: inclinada hacia adelante con extremidades hacia atras.
     * Aire: brazos algo abiertos y piernas juntas colgando.
     */
    private static float[][] pose(State st, float time) {
        float[][] a = new float[N][3];
        float walk = st.walk * (1f - st.run), run = st.run, air = st.air, idle = 1f - Math.max(st.walk, st.air);
        float sw = Mth.sin(st.phase), cw = Mth.cos(st.phase);
        float breathe = Mth.sin(time * 0.09f);
        float sway = Mth.sin(time * 0.06f);

        // brazos: caidos (z), con balanceo
        float armDown = 66f - 12f * air;
        a[ARM_L][2] = -armDown + breathe * 3f * idle - 8f * run;
        a[ARM_R][2] = armDown - breathe * 3f * idle + 8f * run;
        a[FORE_L][2] = -14f - 6f * air;
        a[FORE_R][2] = 14f + 6f * air;
        a[HAND_L][2] = -8f; a[HAND_R][2] = 8f;
        a[ARM_L][0] = -sw * 28f * walk + 38f * run + sway * 4f * idle;
        a[ARM_R][0] = sw * 28f * walk + 38f * run - sway * 4f * idle;
        a[FORE_L][0] = -18f * walk - 30f * run;
        a[FORE_R][0] = -18f * walk - 30f * run;

        // piernas: colgando al flotar; paso al caminar; hacia atras al correr
        float hang = idle * -10f + air * -6f;
        a[THIGH_L][0] = sw * 32f * walk + hang - 28f * run + sway * 3f * idle;
        a[THIGH_R][0] = -sw * 32f * walk + hang - 28f * run - sway * 3f * idle;
        a[SHIN_L][0] = -(idle * 24f + air * 30f) - 28f * walk * (0.5f + 0.5f * cw) - 40f * run;
        a[SHIN_R][0] = -(idle * 24f + air * 30f) - 28f * walk * (0.5f - 0.5f * cw) - 40f * run;
        a[FOOT_L][0] = 14f + 10f * run; a[FOOT_R][0] = 14f + 10f * run;
        a[THIGH_L][2] = 2f; a[THIGH_R][2] = -2f;

        // torso y cabeza
        a[TORSO][0] = -(6f * walk + 24f * run) + breathe * 1.5f;
        a[TORSO][1] = sw * 5f * walk;
        a[TORSO][2] = sway * 3f * idle;
        a[HEAD][0] = 6f * walk + 20f * run - breathe * 2f;   // compensa la inclinacion
        a[HEAD][1] = Mth.sin(time * 0.035f) * 10f * idle - sw * 4f * walk;
        a[HEAD][2] = 4f * Mth.sin(time * 0.05f);
        return a;
    }

    private static void drawModel(PoseStack ps, MultiBufferSource buffers, float[][] ang, float alpha, float r, float g, float b) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEX));
        int a = (int) (255 * Mth.clamp(alpha, 0f, 1f));
        int cr = (int) (255 * r), cg = (int) (255 * g), cb = (int) (255 * b);
        for (int part = 0; part < N; part++) {
            float[] vs = parts[part];
            if (vs.length == 0) continue;
            ps.pushPose();
            applyChain(ps, part, ang);
            PoseStack.Pose pose = ps.last();
            for (int i = 0; i + 14 < vs.length; i += 15) {
                float ax = vs[i], ay = vs[i + 1], az = vs[i + 2];
                float ux = vs[i + 5] - ax, uy = vs[i + 6] - ay, uz = vs[i + 7] - az;
                float vx = vs[i + 10] - ax, vy = vs[i + 11] - ay, vz = vs[i + 12] - az;
                float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
                float len = Mth.sqrt(nx * nx + ny * ny + nz * nz);
                if (len > 1e-6f) { nx /= len; ny /= len; nz /= len; } else { ny = 1f; }
                for (int k = 0; k < 4; k++) {          // quad = triangulo con el ultimo vertice repetido
                    int o = i + Math.min(k, 2) * 5;
                    vc.addVertex(pose, vs[o], vs[o + 1], vs[o + 2])
                            .setColor(cr, cg, cb, a)
                            .setUv(vs[o + 3], vs[o + 4])
                            .setOverlay(OverlayTexture.NO_OVERLAY)
                            .setLight(LightTexture.FULL_BRIGHT)
                            .setNormal(pose, nx, ny, nz);
                }
            }
            ps.popPose();
        }
    }

    /** Aplica, de la raiz a la parte, la rotacion de cada articulacion alrededor de su punto. */
    private static void applyChain(PoseStack ps, int part, float[][] ang) {
        int[] chain = new int[N];
        int n = 0;
        for (int p = part; p >= 0; p = PARENT[p]) chain[n++] = p;
        for (int i = n - 1; i >= 0; i--) {
            int j = chain[i];
            float jx = JOINT[j][0] / 16f, jy = JOINT[j][1] / 16f, jz = JOINT[j][2] / 16f;
            ps.translate(jx, jy, jz);
            ps.mulPose(Axis.YP.rotationDegrees(ang[j][1]));
            ps.mulPose(Axis.XP.rotationDegrees(ang[j][0]));
            ps.mulPose(Axis.ZP.rotationDegrees(ang[j][2]));
            ps.translate(-jx, -jy, -jz);
        }
    }

    /** Astillas afiladas rojas, negras y verdes con borde morado, mas destellos; cambian cada 3 ticks. `center` ya es relativo a la camara. */
    private static void drawBolts(PoseStack ps, MultiBufferSource buffers, Vec3 center, int id, float time, float app) {
        VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
        PoseStack.Pose pose = ps.last();
        RandomSource rng = RandomSource.create(((long) (time / 3f)) * 7919L + id * 31L);
        float al = Mth.clamp(app, 0f, 1f);
        for (int s = 0; s < 16; s++) {
            int c = rng.nextInt(12);
            float r, g, b;
            if (c < 5) { r = 0.96f; g = 0.08f; b = 0.32f; }
            else if (c < 8) { r = 0.1f; g = 1f; b = 0.3f; }
            else { r = 0.03f; g = 0.0f; b = 0.06f; }
            Vec3 base = center.add((rng.nextDouble() - 0.5) * 0.8, (rng.nextDouble() - 0.5) * 1.6, (rng.nextDouble() - 0.5) * 0.5);
            Vec3 out = base.subtract(center);
            Vec3 dir = new Vec3(rng.nextDouble() - 0.5, rng.nextDouble() - 0.5, rng.nextDouble() - 0.5).add(out.scale(1.2)).normalize();
            double len = 0.35 + rng.nextDouble() * 0.75;
            double w = 0.035 + rng.nextDouble() * 0.06;
            Vec3 side = dir.cross(base).normalize().scale(w);
            Vec3 kink = side.scale((rng.nextDouble() - 0.5) * 3.0);
            Vec3 mid = base.add(dir.scale(len * 0.5)).add(kink);
            Vec3 tip = base.add(dir.scale(len)).add(kink.scale(-0.8));
            shard(vc, pose, base, side.scale(1.7), mid, tip, 0.55f, 0.25f, 1f, 0.9f * al);
            shard(vc, pose, base, side, mid, tip, r, g, b, 0.97f * al);
        }
        for (int i = 0; i < 24; i++) {
            Vec3 p = center.add((rng.nextDouble() - 0.5) * 1.6, (rng.nextDouble() - 0.5) * 2.0, (rng.nextDouble() - 0.5) * 1.0);
            float sz = 0.008f + rng.nextFloat() * 0.014f;
            Vec3 sd = p.cross(new Vec3(0, 1, 0)).normalize().scale(sz);
            Vec3 up = new Vec3(0, sz, 0);
            quad(vc, pose, p.add(sd).add(up), p.subtract(sd).add(up), p.subtract(sd).subtract(up), p.add(sd).subtract(up), 1f, 0.8f, 0.9f, 0.9f * al);
        }
    }

    private static void shard(VertexConsumer vc, PoseStack.Pose pose, Vec3 base, Vec3 side, Vec3 mid, Vec3 tip, float r, float g, float b, float a) {
        Vec3 bl = base.add(side), br = base.subtract(side);
        Vec3 ml = mid.add(side.scale(0.5)), mr = mid.subtract(side.scale(0.5));
        quad(vc, pose, bl, br, mr, ml, r, g, b, a);
        quad(vc, pose, ml, mr, tip, tip, r, g, b, a);
        quad(vc, pose, ml, mr, br, bl, r, g, b, a);
        quad(vc, pose, tip, tip, mr, ml, r, g, b, a);
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose pose, Vec3 p1, Vec3 p2, Vec3 p3, Vec3 p4, float r, float g, float b, float a) {
        for (Vec3 v : new Vec3[] {p1, p2, p3, p4})
            vc.addVertex(pose, (float) v.x, (float) v.y, (float) v.z).setColor(r, g, b, a);
    }

    static void reset() { STATES.clear(); }

    private CapriFloat() {}
}
