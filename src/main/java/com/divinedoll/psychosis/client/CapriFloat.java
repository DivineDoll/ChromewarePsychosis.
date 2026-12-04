package com.divinedoll.psychosis.client;

import com.divinedoll.psychosis.PsychosisAddon;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.io.DataInputStream;
import java.util.HashMap;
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

/** Capri flotando detras del jugador que tiene el chip, rodeada de rayos rojos, verdes y morados. */
final class CapriFloat {
    private static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath(PsychosisAddon.MODID, "textures/entity/capri.png");
    private static final ResourceLocation MESH = ResourceLocation.fromNamespaceAndPath(PsychosisAddon.MODID, "capri.mesh");
    private static final float SCALE = 0.85f;
    private static final Map<Integer, Vec3> SMOOTH = new HashMap<>();

    private static float[] verts;   // x y z u v por vertice, 3 por triangulo
    private static boolean failed;

    private static void load() {
        if (verts != null || failed) return;
        try (var in = new DataInputStream(Minecraft.getInstance().getResourceManager().open(MESH))) {
            int n = in.readInt();
            float[] a = new float[n * 5];
            for (int i = 0; i < a.length; i++) a[i] = in.readFloat();
            verts = a;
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
        if (verts == null) return;

        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = e.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        float time = mc.level.getGameTime() + pt;

        for (AbstractClientPlayer p : mc.level.players()) {
            if (!ClientChip.installed(p.getId())) continue;
            float app = ClientChip.appear(p.getId());
            if (app <= 0f) continue;

            float yaw = Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot);
            double px = Mth.lerp(pt, p.xo, p.getX()), py = Mth.lerp(pt, p.yo, p.getY()), pz = Mth.lerp(pt, p.zo, p.getZ());
            double rad = Math.toRadians(yaw);
            Vec3 target = new Vec3(px + Math.sin(rad) * 1.5, py + 0.35 + Math.sin(time * 0.07) * 0.1, pz - Math.cos(rad) * 1.5);
            Vec3 cur = SMOOTH.get(p.getId());
            if (cur == null || cur.distanceToSqr(target) > 64) cur = target;
            cur = cur.add(target.subtract(cur).scale(0.14));
            SMOOTH.put(p.getId(), cur);

            PoseStack ps = e.getPoseStack();
            ps.pushPose();
            ps.translate(cur.x - cam.x, cur.y - cam.y, cur.z - cam.z);
            ps.mulPose(Axis.YP.rotationDegrees(180f - yaw + Mth.sin(time * 0.05f) * 6f));
            float s = SCALE * (0.4f + 0.6f * app);
            ps.scale(s, s, s);
            drawModel(ps, buffers, app);
            ps.popPose();

            drawBolts(e.getPoseStack(), buffers, cur.add(0, 0.8 * SCALE, 0).subtract(cam), p.getId(), time, app);
        }
        buffers.endBatch(RenderType.entityTranslucentEmissive(TEX));
        buffers.endBatch(RenderType.lightning());
    }

    private static void drawModel(PoseStack ps, MultiBufferSource buffers, float alpha) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEX));
        PoseStack.Pose pose = ps.last();
        int a = (int) (255 * Mth.clamp(alpha, 0f, 1f));
        for (int i = 0; i + 14 < verts.length; i += 15) {
            float ax = verts[i], ay = verts[i + 1], az = verts[i + 2];
            float ux = verts[i + 5] - ax, uy = verts[i + 6] - ay, uz = verts[i + 7] - az;
            float vx = verts[i + 10] - ax, vy = verts[i + 11] - ay, vz = verts[i + 12] - az;
            float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
            float len = Mth.sqrt(nx * nx + ny * ny + nz * nz);
            if (len > 1e-6f) { nx /= len; ny /= len; nz /= len; } else { ny = 1f; }
            for (int k = 0; k < 3; k++) {
                int o = i + k * 5;
                vc.addVertex(pose, verts[o], verts[o + 1], verts[o + 2])
                        .setColor(255, 255, 255, a)
                        .setUv(verts[o + 3], verts[o + 4])
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(LightTexture.FULL_BRIGHT)
                        .setNormal(pose, nx, ny, nz);
            }
            // cuarto vertice repetido para completar el quad que espera el formato
            int o = i + 10;
            vc.addVertex(pose, verts[o], verts[o + 1], verts[o + 2])
                    .setColor(255, 255, 255, a)
                    .setUv(verts[o + 3], verts[o + 4])
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightTexture.FULL_BRIGHT)
                    .setNormal(pose, nx, ny, nz);
        }
    }

    /** Rayos dentados que cambian cada 2 ticks (rojo, verde y un halo morado). `center` ya es relativo a la camara. */
    private static void drawBolts(PoseStack ps, MultiBufferSource buffers, Vec3 center, int id, float time, float app) {
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        PoseStack.Pose pose = ps.last();
        RandomSource rng = RandomSource.create(((long) (time / 2f)) * 7919L + id * 31L);
        int bolts = 9;
        for (int b = 0; b < bolts; b++) {
            boolean green = b % 3 == 0;
            float r = green ? 0.2f : 1f, g = green ? 1f : 0.12f, bl = green ? 0.35f : 0.32f;
            Vec3 p = center.add((rng.nextDouble() - 0.5) * 0.9, (rng.nextDouble() - 0.5) * 1.3, (rng.nextDouble() - 0.5) * 0.7);
            Vec3 dir = new Vec3(rng.nextDouble() - 0.5, rng.nextDouble() - 0.5, rng.nextDouble() - 0.5).normalize();
            int segs = 5 + rng.nextInt(5);
            for (int i = 0; i < segs; i++) {
                Vec3 q = p.add(dir.scale(0.12 + rng.nextDouble() * 0.2))
                        .add((rng.nextDouble() - 0.5) * 0.22, (rng.nextDouble() - 0.5) * 0.22, (rng.nextDouble() - 0.5) * 0.22);
                float fade = (1f - i / (float) segs) * app;
                ribbon(vc, pose, p, q, 0.07f, 0.6f, 0.2f, 1f, 0.35f * fade);   // halo morado
                ribbon(vc, pose, p, q, 0.025f, r, g, bl, 0.95f * fade);          // nucleo
                p = q;
                if (rng.nextInt(4) == 0) dir = new Vec3(rng.nextDouble() - 0.5, rng.nextDouble() - 0.5, rng.nextDouble() - 0.5).normalize();
            }
        }
    }

    /** Cinta que mira a la camara (posiciones relativas a la camara), en ambos sentidos para no depender del culling. */
    private static void ribbon(VertexConsumer vc, PoseStack.Pose pose, Vec3 a, Vec3 b, float w, float r, float g, float bl, float al) {
        Vec3 dir = b.subtract(a);
        Vec3 side = dir.cross(a.add(b).scale(0.5)).normalize().scale(w);
        quad(vc, pose, a.add(side), a.subtract(side), b.subtract(side), b.add(side), r, g, bl, al);
        quad(vc, pose, a.add(side), b.add(side), b.subtract(side), a.subtract(side), r, g, bl, al);
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose pose, Vec3 p1, Vec3 p2, Vec3 p3, Vec3 p4, float r, float g, float b, float a) {
        for (Vec3 v : new Vec3[] {p1, p2, p3, p4})
            vc.addVertex(pose, (float) v.x, (float) v.y, (float) v.z).setColor(r, g, b, a);
    }

    static void reset() { SMOOTH.clear(); }

    private CapriFloat() {}
}
