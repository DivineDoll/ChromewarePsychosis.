package com.divinedoll.psychosis.client;

import com.divinedoll.psychosis.PsychosisAddon;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Capri flotando junto al jugador que tiene el chip, hecha con imagenes PNG planas que siempre
 * miran a la camara (como en el anime), con brillo morado y astillas que suben y se desvanecen.
 *
 * Capri DECIDE donde ponerse (cada eleccion dura un rato y es al azar):
 *  - Contigo en movimiento: camina/flota a tu lado o detras (imagen "walk", mirando hacia donde vas).
 *  - Si te quedas quieto unos segundos: se pone al FRENTE tuyo, sentada en el aire, mirandote ("wait"),
 *    o se sube a tu HOMBRO ("shoulder").
 *  - Si saltas o caes: imagen "air".
 *
 * Arte de Capri: ilustraciones de fan art hechas a partir de referencias del anime.
 * Ver los creditos en el README.
 */
final class CapriFloat {
    private static final int IDLE = 0, WALK = 1, AIR = 2, WAIT = 3, SHOULDER = 4;
    private static final ResourceLocation[] TEX = {
            tex("capri_idle"), tex("capri_walk"), tex("capri_air"), tex("capri_wait"), tex("capri_shoulder")};
    /** Tamaño en pixeles de cada imagen (ancho, alto), para conservar su proporcion. */
    private static final float[] PX_W = {318f, 310f, 319f, 350f, 411f};
    private static final float[] PX_H = {651f, 651f, 600f, 433f, 353f};
    /** Altura de Capri en bloques (la imagen de reposo). Cambialo para hacerla mas grande o chica. */
    private static final float HEIGHT = 1.9f;
    /** Ancho en bloques de Capri cuando esta en tu hombro. */
    private static final float SHOULDER_WIDTH = 0.6f;
    /** La imagen de caminar mira hacia la izquierda de la pantalla (ponlo en false si la cambias por otra que mire a la derecha). */
    private static final boolean WALK_FACES_LEFT = true;
    /** Ticks (20 = 1 segundo) que tienes que quedarte quieto para que ella decida ponerse al frente o en tu hombro. */
    private static final float STILL_TICKS = 60f;
    /** Tiempo minimo (ticks) que se queda en un sitio antes de volver a decidir. */
    private static final int HOLD_MIN = 240, HOLD_RANGE = 400;
    /** A cuantos bloques al frente se pone cuando te espera. */
    private static final double FRONT_DIST = 2.6;
    /** Cuanto tarda (en ticks) el cambio entre dos imagenes. */
    private static final float FADE_TICKS = 6f;
    /** Lugares donde camina contigo: {adelante, derecha} en bloques, relativos a ti. */
    private static final double[][] SLOTS = {{-1.5, 0}, {-1.2, 0.95}, {-1.2, -0.95}, {0.2, 1.4}, {0.2, -1.4}};

    private enum Mode { FOLLOW, FRONT, SHOULDER }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(PsychosisAddon.MODID, "textures/entity/" + name + ".png");
    }

    /** Bloques por pixel de cada imagen; las de espera y hombro se ajustan por su ancho. */
    private static float scale(int pose) {
        float k = HEIGHT / PX_H[IDLE];
        if (pose == WAIT) return PX_W[IDLE] * k / PX_W[WAIT];
        if (pose == SHOULDER) return SHOULDER_WIDTH / PX_W[SHOULDER];
        return k;
    }

    /** Estado de animacion y de decisiones por jugador. */
    private static final class State {
        Vec3 pos;
        Mode mode = Mode.FOLLOW;
        RandomSource rng = RandomSource.create();
        float lastTime = -1f, phase, walk, run, air, speed, idleT, fx, fz, modeT, holdFor, slotT, slotHold = 200f;
        double lpx, lpz;
        boolean hasLast, faceRight;
        int slot, side = 1, cur = IDLE, prev = IDLE;
        float fade = 1f;
    }
    private static final Map<Integer, State> STATES = new HashMap<>();

    private static boolean free(Minecraft mc, double x, double y, double z) {
        BlockPos a = BlockPos.containing(x, y, z), b = a.above();
        return mc.level.getBlockState(a).getCollisionShape(mc.level, a).isEmpty()
                && mc.level.getBlockState(b).getCollisionShape(mc.level, b).isEmpty();
    }

    /** Punto libre por delante del jugador (mas cerca si hay paredes). */
    private static Vec3 findFront(Minecraft mc, double px, double py, double pz, double fx, double fz) {
        for (double d = FRONT_DIST; d > 1.0; d -= 0.6)
            if (free(mc, px + fx * d, py + 0.6, pz + fz * d)) return new Vec3(px + fx * d, py, pz + fz * d);
        return new Vec3(px + fx * 1.2, py, pz + fz * 1.2);
    }

    private static void setMode(State st, Mode m) {
        st.mode = m;
        st.modeT = 0f;
        st.holdFor = HOLD_MIN + st.rng.nextInt(HOLD_RANGE);
        st.side = st.rng.nextBoolean() ? 1 : -1;
    }

    static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        boolean any = false;
        for (AbstractClientPlayer p : mc.level.players()) if (ClientChip.installed(p.getId())) { any = true; break; }
        if (!any) return;

        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = e.getCamera().getPosition();
        float camYaw = e.getCamera().getYRot();
        double cr = Math.toRadians(camYaw);
        double camRx = -Math.cos(cr), camRz = -Math.sin(cr);          // derecha de la pantalla en el mundo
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
            double bfx = -Math.sin(rad), bfz = Math.cos(rad);          // hacia donde mira tu cuerpo
            double brx = -Math.cos(rad), brz = -Math.sin(rad);         // tu derecha
            float dt = st.lastTime < 0f ? 0f : Mth.clamp(time - st.lastTime, 0f, 4f);
            st.lastTime = time;

            // hacia donde camina el jugador y si se esta moviendo
            if (st.pos == null) { st.fx = (float) bfx; st.fz = (float) bfz; st.holdFor = 300f; }
            float pv = 0f;
            if (st.hasLast && dt > 0f) {
                double mx = px - st.lpx, mz = pz - st.lpz, l = Math.hypot(mx, mz);
                pv = (float) (l / dt);
                if (pv > 0.04f && l > 1e-5) { st.fx += ((float) (mx / l) - st.fx) * 0.25f; st.fz += ((float) (mz / l) - st.fz) * 0.25f; }
            }
            st.lpx = px; st.lpz = pz; st.hasLast = true;
            boolean moving = pv > 0.05f;
            st.idleT = moving ? 0f : st.idleT + dt;
            st.modeT += dt;
            st.slotT += dt;

            // ---- Capri decide donde ponerse ----
            switch (st.mode) {
                case FOLLOW -> {
                    if (st.slotT > st.slotHold) { st.slot = st.rng.nextInt(SLOTS.length); st.slotT = 0f; st.slotHold = 160 + st.rng.nextInt(300); }
                    if (!moving && st.idleT > STILL_TICKS && st.modeT > 140f)
                        setMode(st, st.rng.nextInt(100) < 60 ? Mode.FRONT : Mode.SHOULDER);
                }
                case FRONT -> {
                    if (moving) { st.mode = Mode.FOLLOW; st.modeT = 0f; }
                    else if (st.modeT > st.holdFor) setMode(st, st.rng.nextBoolean() ? Mode.SHOULDER : Mode.FOLLOW);
                }
                case SHOULDER -> { if (st.modeT > st.holdFor) { st.mode = Mode.FOLLOW; st.modeT = 0f; } }
            }

            // ---- a donde va ----
            Vec3 target;
            float lerp = 0.14f;
            switch (st.mode) {
                case FRONT -> {
                    Vec3 f = findFront(mc, px, py, pz, bfx, bfz);
                    target = new Vec3(f.x, py + 0.45 + Math.sin(time * 0.07) * 0.08, f.z);
                }
                case SHOULDER -> {
                    double h = p.getBbHeight() * 0.73;
                    target = new Vec3(px + brx * 0.42 * st.side, py + h + 0.25 + Math.sin(time * 0.08) * 0.015, pz + brz * 0.42 * st.side);
                    lerp = 0.22f;
                }
                default -> {
                    double[] sl = SLOTS[st.slot];
                    target = new Vec3(px + bfx * sl[0] + brx * sl[1], py + 0.35 + Math.sin(time * 0.07) * 0.1, pz + bfz * sl[0] + brz * sl[1]);
                }
            }
            if (st.pos == null || st.pos.distanceToSqr(target) > 400) st.pos = target;
            Vec3 before = st.pos;
            double dist = Math.hypot(target.x - st.pos.x, target.z - st.pos.z);
            if (dist > 3.0) lerp = Math.max(lerp, 0.22f);
            st.pos = st.pos.add(target.subtract(st.pos).scale(lerp));
            boolean arrived = Math.hypot(target.x - st.pos.x, target.z - st.pos.z) < 0.5;

            // velocidad de Capri (para elegir la imagen) y mezcla suave entre estados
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

            int want;
            if (st.mode == Mode.SHOULDER && arrived) want = SHOULDER;
            else if (st.air > 0.5f) want = AIR;
            else if (st.mode == Mode.FRONT && arrived && st.speed < 0.05f) want = WAIT;
            else if (st.walk > 0.5f) want = WALK;
            else want = IDLE;
            if (want != st.cur) { st.prev = st.cur; st.cur = want; st.fade = 0f; }
            if (st.fade < 1f) st.fade = Math.min(1f, st.fade + dt / FADE_TICKS);

            // al caminar mira hacia donde vas (izquierda o derecha de la pantalla)
            double fl = Math.max(0.001, Math.hypot(st.fx, st.fz));
            double side = (st.fx * camRx + st.fz * camRz) / fl;
            if (side > 0.3) st.faceRight = true; else if (side < -0.3) st.faceRight = false;
            boolean flipWalk = st.faceRight == WALK_FACES_LEFT;

            // balanceo: pasos al caminar, flotando suave en reposo, casi quieta esperando o en el hombro
            boolean calm = st.cur == WAIT || st.cur == SHOULDER;
            float step = Mth.abs(Mth.sin(st.phase)) * 0.07f * st.walk;
            float bob = Mth.sin(time * 0.09f) * (calm ? 0.03f : 0.05f) + step;
            float tilt = calm ? Mth.sin(time * 0.04f) * 1.5f
                    : Mth.sin(time * 0.05f) * 2f + (st.cur == WALK ? Mth.sin(st.phase) * 6f * st.walk : 0f);
            float lift = st.cur == WAIT ? 0.1f : 0f;

            PoseStack ps = e.getPoseStack();
            ps.pushPose();
            ps.translate(st.pos.x - cam.x, st.pos.y - cam.y - 0.25 + bob + lift, st.pos.z - cam.z);
            ps.mulPose(Axis.YP.rotationDegrees(180f - camYaw));     // siempre mirando a la camara
            float s = 0.4f + 0.6f * app;
            ps.scale(s, s, s);
            float midY = PX_H[st.cur] * scale(st.cur) * 0.5f;
            ps.translate(0, midY, 0);
            ps.mulPose(Axis.ZP.rotationDegrees(tilt));
            ps.translate(0, -midY, 0);

            boolean flipCur = st.cur == WALK && flipWalk, flipPrev = st.prev == WALK && flipWalk;
            // brillo morado alrededor (como en la pagina web): la imagen en morado, corrida un poco hacia los lados
            float g = 0.03f;
            float[][] glow = {{g, 0}, {-g, 0}, {0, g}, {0, -g}};
            for (float[] o : glow) {
                ps.pushPose();
                ps.translate(o[0], o[1], 0.01);
                drawSprite(ps, buffers, st.cur, app * 0.3f, 0.55f, 0.24f, 1f, flipCur);
                ps.popPose();
            }
            // imagen anterior (se desvanece) y despues la actual
            if (st.fade < 1f) drawSprite(ps, buffers, st.prev, app * (1f - st.fade), 1f, 1f, 1f, flipPrev);
            ps.translate(0, 0, -0.005);
            drawSprite(ps, buffers, st.cur, app * (st.fade < 1f ? st.fade : 1f), 1f, 1f, 1f, flipCur);
            ps.popPose();

            drawShards(e.getPoseStack(), buffers, st.pos.add(0, midY - 0.25 + bob + lift, 0).subtract(cam), camRx, camRz, midY, p.getId(), time, app);
        }
        for (ResourceLocation t : TEX) buffers.endBatch(RenderType.entityTranslucentEmissive(t));
        buffers.endBatch(RenderType.debugQuads());
    }

    /** Dibuja una imagen de Capri: plana, centrada en x y con los pies en y = 0. */
    private static void drawSprite(PoseStack ps, MultiBufferSource buffers, int pose, float alpha, float r, float g, float b, boolean flip) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEX[pose]));
        float k = scale(pose);
        float hw = PX_W[pose] * k * 0.5f, h = PX_H[pose] * k;
        float u0 = flip ? 1f : 0f, u1 = flip ? 0f : 1f;
        int a = (int) (255 * Mth.clamp(alpha, 0f, 1f));
        int cr = (int) (255 * r), cg = (int) (255 * g), cb = (int) (255 * b);
        PoseStack.Pose pose3 = ps.last();
        vertex(vc, pose3, -hw, 0, u0, 1f, cr, cg, cb, a);
        vertex(vc, pose3, hw, 0, u1, 1f, cr, cg, cb, a);
        vertex(vc, pose3, hw, h, u1, 0f, cr, cg, cb, a);
        vertex(vc, pose3, -hw, h, u0, 0f, cr, cg, cb, a);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float u, float v, int r, int g, int b, int a) {
        vc.addVertex(pose, x, y, 0f)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0f, 0f, 1f);
    }

    /**
     * Astillas como en la pagina web: cristales rojos, verdes y negros con brillo morado que suben
     * girando y se desvanecen, siempre de frente a la camara. `center` ya es relativo a la camara.
     */
    private static void drawShards(PoseStack ps, MultiBufferSource buffers, Vec3 center, double rx, double rz, float midY, int id, float time, float app) {
        VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
        PoseStack.Pose pose = ps.last();
        float al = Mth.clamp(app, 0f, 1f);
        for (int i = 0; i < 18; i++) {
            RandomSource rng = RandomSource.create(id * 7919L + i * 104729L);
            float period = 55f + rng.nextFloat() * 70f;                       // ticks que dura cada astilla
            float life = ((time + rng.nextFloat() * period) % period) / period;
            double ox = (rng.nextDouble() - 0.5) * 1.0;                         // reparto horizontal
            double oy = -midY * 0.9 + rng.nextDouble() * midY * 1.4;           // altura de inicio
            double rise = life * 0.45;
            float w = 0.03f + rng.nextFloat() * 0.05f, l = 0.09f + rng.nextFloat() * 0.16f;
            float spin = (float) Math.toRadians(rng.nextFloat() * 360f + life * 160f);
            int c = rng.nextInt(10);
            float r, g, b;
            if (c < 4) { r = 0.96f; g = 0.08f; b = 0.31f; }
            else if (c < 7) { r = 0.1f; g = 1f; b = 0.3f; }
            else { r = 0.04f; g = 0f; b = 0.07f; }
            float a = al * (1f - life) * Math.min(1f, life * 6f);
            Vec3 p = center.add(rx * ox, oy + rise, rz * ox);
            crystal(vc, pose, p, rx, rz, w * 1.5f, l * 1.4f, spin, 0.55f, 0.24f, 1f, a * 0.55f);   // brillo morado
            crystal(vc, pose, p, rx, rz, w, l, spin, r, g, b, a * 0.95f);
        }
    }

    /** Un cristal de 4 puntas (misma forma que en la pagina web) mirando a la camara. */
    private static void crystal(VertexConsumer vc, PoseStack.Pose pose, Vec3 p, double rx, double rz, float w, float l, float spin, float r, float g, float b, float a) {
        float[][] pts = {{0f, 0.5f * l}, {0.5f * w, -0.2f * l}, {0.1f * w, -0.5f * l}, {-0.5f * w, -0.1f * l}};
        float cs = Mth.cos(spin), sn = Mth.sin(spin);
        for (float[] q : pts) {
            float x = q[0] * cs - q[1] * sn, y = q[0] * sn + q[1] * cs;
            vc.addVertex(pose, (float) (p.x + rx * x), (float) (p.y + y), (float) (p.z + rz * x)).setColor(r, g, b, a);
        }
    }

    static void reset() { STATES.clear(); }

    private CapriFloat() {}
}
