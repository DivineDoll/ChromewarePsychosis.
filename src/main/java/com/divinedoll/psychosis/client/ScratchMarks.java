package com.divinedoll.psychosis.client;

import com.divinedoll.psychosis.PsyConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayDeque;
import java.util.Iterator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Marcas de corte que dejan las Mantis Blades en los bloques (solo visuales, en este cliente). */
final class ScratchMarks {
    private static final long LIFE_MS = 5 * 60_000L, FADE_MS = 20_000L;
    private static final int MAX = 300;

    private record Mark(BlockPos pos, Direction face, float u, float v, float ang, long ms) {}

    private static final ArrayDeque<Mark> MARKS = new ArrayDeque<>();
    private static final RandomSource RNG = RandomSource.create();

    /** Una marca de tres rayones en la cara `face` del bloque `pos`, a la altura `y` (coordenada de mundo). */
    static void add(Level level, BlockPos pos, Direction face, double y, boolean leftHand) {
        if (!PsyConfig.MANTIS_MARKS.get() || face.getAxis().isVertical()) return;
        if (level.getBlockState(pos).isAir()) return;
        float v = (float) Math.max(-0.38, Math.min(0.38, y - pos.getY() - 0.5));
        float u = (leftHand ? 0.22f : -0.22f) + (RNG.nextFloat() - 0.5f) * 0.3f;
        float ang = (float) Math.toRadians(35 + RNG.nextInt(30)) * (RNG.nextBoolean() ? 1 : -1);
        MARKS.addLast(new Mark(pos.immutable(), face, u, v, ang, System.currentTimeMillis()));
        while (MARKS.size() > MAX) MARKS.removeFirst();
    }

    static void clear() { MARKS.clear(); }

    static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || MARKS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 cam = e.getCamera().getPosition();
        long now = System.currentTimeMillis();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.lines());
        PoseStack.Pose pose = e.getPoseStack().last();

        Iterator<Mark> it = MARKS.iterator();
        while (it.hasNext()) {
            Mark m = it.next();
            long age = now - m.ms();
            if (age > LIFE_MS || mc.level.getBlockState(m.pos()).isAir()) { it.remove(); continue; }
            Vec3 c = Vec3.atCenterOf(m.pos());
            if (c.distanceToSqr(cam) > 48 * 48) continue;
            float alpha = age > LIFE_MS - FADE_MS ? (LIFE_MS - age) / (float) FADE_MS : 1f;

            Vec3 n = new Vec3(m.face().getStepX(), 0, m.face().getStepZ());
            Vec3 t1 = new Vec3(n.z, 0, -n.x);
            Vec3 t2 = new Vec3(0, 1, 0);
            Vec3 d = t1.scale(Math.cos(m.ang())).add(t2.scale(Math.sin(m.ang())));
            Vec3 perp = t1.scale(-Math.sin(m.ang())).add(t2.scale(Math.cos(m.ang())));
            Vec3 mid = c.add(n.scale(0.507)).add(t1.scale(m.u())).add(t2.scale(m.v()));
            for (int k = -1; k <= 1; k++) {
                Vec3 o = mid.add(perp.scale(k * 0.05));
                Vec3 a = o.subtract(d.scale(0.16)).subtract(cam);
                Vec3 b = o.add(d.scale(0.16)).subtract(cam);
                vc.addVertex(pose, (float) a.x, (float) a.y, (float) a.z)
                        .setColor(0.05f, 0.05f, 0.06f, 0.85f * alpha).setNormal(pose, (float) d.x, (float) d.y, (float) d.z);
                vc.addVertex(pose, (float) b.x, (float) b.y, (float) b.z)
                        .setColor(0.05f, 0.05f, 0.06f, 0.85f * alpha).setNormal(pose, (float) d.x, (float) d.y, (float) d.z);
            }
        }
        buffers.endBatch(RenderType.lines());
    }

    private ScratchMarks() {}
}
