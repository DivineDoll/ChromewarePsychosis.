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

/** Capri flotando detras del jugador que tiene el chip, . */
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
            ps.mulPose(Axis.YP.rotationDegrees(-yaw + Mth.sin(time * 0.05f) * 6f));
            float s = SCALE * (0.4f + 0.6f * app);
            ps.scale(s, s, s);
            drawModel(ps, buffers, app);
            ps.popPose();

            drawBolts(e.getPoseStack(), buffers, cur.add(0, 0.8 * SCALE, 0).subtract(cam), p.getId(), time, app);
        }
        buffers.endBatch(RenderType.entityTranslucentEmissive(TEX));
        buffers.endBatch(RenderType.debugQuads());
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

    /** Astillas afiladas rojas, negras y verdes con borde morado, mas destellos; cambian cada 3 ticks. `center` ya es relativo a la camara. */
    private static void drawBolts(PoseStack ps, MultiBufferSource buffers, Vec3 center, int id, float time, float app) {
        VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
        PoseStack.Pose pose = ps.last();
        RandomSource rng = RandomSource.create(((long) (time / 3f)) * 7919L + id * 31L);
        float al = Mth.clamp(app, 0f, 1f);
        for (int s = 0; s < 16; s++) {
            int c = rng.nextInt(12);
            float r, g, b;
            if (c < 5) { r = 0.96f; g = 0.08f; b = 0.32f; }          // rojo
            else if (c < 8) { r = 0.1f; g = 1f; b = 0.3f; }          // verde
            else { r = 0.03f; g = 0.0f; b = 0.06f; }                 // negro
            Vec3 base = center.add((rng.nextDouble() - 0.5) * 0.8, (rng.nextDouble() - 0.5) * 1.6, (rng.nextDouble() - 0.5) * 0.5);
            Vec3 out = base.subtract(center);
            Vec3 dir = new Vec3(rng.nextDouble() - 0.5, rng.nextDouble() - 0.5, rng.nextDouble() - 0.5).add(out.scale(1.2)).normalize();
            double len = 0.35 + rng.nextDouble() * 0.75;
            double w = 0.035 + rng.nextDouble() * 0.06;
            Vec3 side = dir.cross(base).normalize().scale(w);
            Vec3 kink = side.scale((rng.nextDouble() - 0.5) * 3.0);
            Vec3 mid = base.add(dir.scale(len * 0.5)).add(kink);
            Vec3 tip = base.add(dir.scale(len)).add(kink.scale(-0.8));
            shard(vc, pose, base, side.scale(1.7), mid, tip, 0.55f, 0.25f, 1f, 0.9f * al);   // borde morado
            shard(vc, pose, base, side, mid, tip, r, g, b, 0.97f * al);                        // astilla
        }
        for (int i = 0; i < 24; i++) {                                                         // destellos
            Vec3 p = center.add((rng.nextDouble() - 0.5) * 1.6, (rng.nextDouble() - 0.5) * 2.0, (rng.nextDouble() - 0.5) * 1.0);
            float sz = 0.008f + rng.nextFloat() * 0.014f;
            Vec3 sd = p.cross(new Vec3(0, 1, 0)).normalize().scale(sz);
            Vec3 up = new Vec3(0, sz, 0);
            quad(vc, pose, p.add(sd).add(up), p.subtract(sd).add(up), p.subtract(sd).subtract(up), p.add(sd).subtract(up), 1f, 0.8f, 0.9f, 0.9f * al);
        }
    }

    /** Astilla: base ancha, un quiebre a mitad y punta afilada. */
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

    static void reset() { SMOOTH.clear(); }

    private CapriFloat() {}
}
