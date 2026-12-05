package com.divinedoll.psychosis.client;

import com.chromeware.client.cyberware.FreeHands;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/**
 * Animaciones propias en primera persona (dibujan los brazos del jugador a mano):
 *  - inmunosupresor: sacas la jeringa, extiendes el otro antebrazo, clavas, presionas, retiras.
 *  - Monowire (G): echas la muñeca atras, la lanzas al frente y la mantienes tensa; la otra mano se apoya atras.
 */
public final class FirstPersonAnims {
    private static Method selfInjecting, ticks;
    private static boolean failed;

    private static void init() {
        if (selfInjecting != null || failed) return;
        try {
            Class<?> c = Class.forName("com.chromeware.client.humanity.SyringeAnimation");
            selfInjecting = c.getDeclaredMethod("selfInjecting", net.minecraft.client.player.AbstractClientPlayer.class);
            ticks = c.getDeclaredMethod("ticks", net.minecraft.client.player.AbstractClientPlayer.class, float.class);
            selfInjecting.setAccessible(true);
            ticks.setAccessible(true);
        } catch (Throwable t) {
            fail("no se pudo enganchar la animacion de la jeringa de Chromeware", t);
        }
    }

    private static void fail(String msg, Throwable t) {
        failed = true;
        LogUtils.getLogger().error("[chromeware_psychosis] " + msg, t);
    }

    /** Lo usa el mixin de Chromeware: true mientras mi animacion de la jeringa sustituye a la suya. */
    public static boolean syringeActive() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return false;
        init();
        if (failed) return false;
        try {
            return (Boolean) selfInjecting.invoke(null, p) && heldSyringeHand(p) != null;
        } catch (Throwable t) {
            fail("fallo al consultar la jeringa", t);
            return false;
        }
    }

    private static boolean syringe(ItemStack s) {
        return s.getItem() instanceof com.chromeware.humanity.ImmunosuppressantItem
                || s.getItem() instanceof com.chromeware.humanity.EmptySyringeItem;
    }

    private static InteractionHand heldSyringeHand(LocalPlayer p) {
        return syringe(p.getMainHandItem()) ? InteractionHand.MAIN_HAND
                : syringe(p.getOffhandItem()) ? InteractionHand.OFF_HAND : null;
    }

    private static HumanoidArm armOf(LocalPlayer p, InteractionHand h) {
        return h == InteractionHand.MAIN_HAND ? p.getMainArm() : p.getMainArm().getOpposite();
    }

    // ---------- utilidades ----------

    private static float smooth(float x) {
        float c = Mth.clamp(x, 0f, 1f);
        return c * c * (3f - 2f * c);
    }

    /** Interpola entre filas {t, v1, v2, ...} con suavizado. */
    private static float[] keys(float t, float[][] k) {
        if (t <= k[0][0]) return java.util.Arrays.copyOfRange(k[0], 1, k[0].length);
        for (int i = 1; i < k.length; i++) {
            if (t <= k[i][0]) {
                float f = smooth((t - k[i - 1][0]) / (k[i][0] - k[i - 1][0]));
                float[] out = new float[k[i].length - 1];
                for (int j = 0; j < out.length; j++) out[j] = Mth.lerp(f, k[i - 1][j + 1], k[i][j + 1]);
                return out;
            }
        }
        return java.util.Arrays.copyOfRange(k[k.length - 1], 1, k[k.length - 1].length);
    }

    /**
     * Coloca el brazo: desplazamiento (dentro = hacia el centro) y giros alrededor de la base del brazo.
     * v = {dentro, arriba, adelante, rx, rz}; `sign` = +1 derecho, -1 izquierdo.
     */
    private static void place(PoseStack ps, float sign, float in, float up, float fwd, float rx, float rz) {
        ps.translate(-sign * in, up, -fwd);
        ps.translate(sign * 0.64f, -0.6f, -0.72f);
        ps.mulPose(Axis.ZP.rotationDegrees(sign * rz));
        ps.mulPose(Axis.XP.rotationDegrees(rx));
        ps.translate(-sign * 0.64f, 0.6f, 0.72f);
    }

    private static void drawArm(Minecraft mc, RenderHandEvent e, PoseStack ps, InteractionHand hand, HumanoidArm arm) {
        if (mc.gameRenderer.itemInHandRenderer instanceof FreeHands.ArmView view)
            view.chrome$renderImplantArm(new RenderHandEvent(hand, ps, e.getMultiBufferSource(), e.getPackedLight(),
                    e.getPartialTick(), e.getInterpolatedPitch(), 0f, 0f, ItemStack.EMPTY), arm);
    }

    // ---------- entrada ----------

    public static void onHand(RenderHandEvent e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || failed) return;
        try {
            ClientRope.Hook hook = ClientRope.get(p.getId());
            if (hook != null) {
                rope(mc, e, p, hook);
                return;
            }
            init();
            if (failed || !(Boolean) selfInjecting.invoke(null, p)) return;
            InteractionHand h = heldSyringeHand(p);
            if (h == null) return;
            syringeAnim(mc, e, p, h);
        } catch (Throwable t) {
            fail("fallo la animacion en primera persona", t);
        }
    }

    // ---------- inmunosupresor ----------

    private static void syringeAnim(Minecraft mc, RenderHandEvent e, LocalPlayer p, InteractionHand h) throws Exception {
        e.setCanceled(true);
        if (e.getHand() != h) return;            // todo se dibuja una sola vez, en la mano de la jeringa
        float t = (Float) ticks.invoke(null, p, e.getPartialTick());
        HumanoidArm armH = armOf(p, h);
        HumanoidArm armT = armH.getOpposite();
        InteractionHand handT = h == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        float sH = armH == HumanoidArm.RIGHT ? 1f : -1f, sT = -sH;
        ItemStack stack = p.getItemInHand(h);

        // mano que sostiene: {dentro, arriba, adelante, rx, rz, inclinacion jeringa}
        // (valores suaves: los brazos nunca se cruzan de mas ni se giran de lado; ajusta aqui si quieres mas movimiento)
        float[] a = keys(t, new float[][] {
                {0, 0, 0, 0, 0, 0, 0}, {14, 0.08f, 0.30f, 0.10f, -10, 8, -20},
                {30, 0.30f, 0.40f, 0.18f, -20, 20, -50}, {42, 0.36f, 0.26f, 0.22f, -26, 24, -70},
                {66, 0.36f, 0.26f, 0.22f, -26, 24, -70}, {78, 0.24f, 0.40f, 0.12f, -12, 12, -35}, {96, 0, 0, 0, 0, 0, 0}});
        // antebrazo que recibe: sube cruzando la pantalla
        float[] b = keys(t, new float[][] {
                {0, 0, 0, 0, 0, 0}, {24, 0.26f, 0.24f, 0.12f, -20, 12},
                {40, 0.42f, 0.32f, 0.18f, -28, 24}, {72, 0.42f, 0.32f, 0.18f, -28, 24}, {90, 0, 0, 0, 0, 0}});
        // temblor al clavar y presionar
        float shake = t > 42f && t < 70f ? Mth.sin(t * 2.4f) * 0.006f : 0f;
        float push = t > 50f && t < 66f ? Mth.sin((t - 50f) / 16f * Mth.PI) * 0.03f : 0f;

        PoseStack ps = e.getPoseStack();
        // brazo que recibe
        ps.pushPose();
        place(ps, sT, b[0], b[1] + shake, b[2], b[3], b[4]);
        drawArm(mc, e, ps, handT, armT);
        ps.popPose();
        // brazo que sostiene + jeringa
        ps.pushPose();
        place(ps, sH, a[0], a[1] - shake - push * 0.4f, a[2] + push, a[3], a[4]);
        drawArm(mc, e, ps, h, armH);
        ps.translate(sH * 0.56f, -0.52f, -0.72f);
        ps.mulPose(Axis.XP.rotationDegrees(a[5]));
        mc.gameRenderer.itemInHandRenderer.renderItem(p, stack,
                armH == HumanoidArm.RIGHT ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                armH == HumanoidArm.LEFT, ps, e.getMultiBufferSource(), e.getPackedLight());
        ps.popPose();
    }

    // ---------- Monowire (G) ----------

    private static void rope(Minecraft mc, RenderHandEvent e, LocalPlayer p, ClientRope.Hook hook) {
        e.setCanceled(true);
        HumanoidArm monoArm = ClientRope.arm(p);
        HumanoidArm arm = armOf(p, e.getHand());
        float sign = arm == HumanoidArm.RIGHT ? 1f : -1f;
        float t = hook.age();
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        if (arm == monoArm) {
            // echa la muñeca atras, la lanza al frente y la mantiene tensa
            float[] a = keys(t, new float[][] {
                    {0, 0, 0, 0, 0, 0}, {3, 0.12f, -0.22f, 0.12f, 34, 4}, {6, 0.30f, 0.52f, 0.36f, -62, 14},
                    {10, 0.34f, 0.46f, 0.34f, -70, 12}});
            float quiver = t > 10f ? Mth.sin(t * 1.9f) * 0.008f : 0f;
            place(ps, sign, a[0], a[1] + quiver, a[2], a[3], a[4]);
        } else {
            // la otra mano se apoya hacia atras y abajo, abierta
            float[] b = keys(t, new float[][] {{0, 0, 0, 0, 0, 0}, {8, -0.14f, -0.12f, -0.10f, 28, -16}});
            place(ps, sign, b[0], b[1], b[2], b[3], b[4]);
        }
        drawArm(mc, e, ps, e.getHand(), arm);
        ps.popPose();
    }

    private FirstPersonAnims() {}
}
