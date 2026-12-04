package com.divinedoll.psychosis.client;

import com.chromeware.client.cyberware.FreeHands;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/**
 * Chromeware dibuja en primera persona la jeringa y el brazo que se inyecta, pero no la mano que la sostiene.
 * Aqui se dibuja tambien esa mano, siguiendo la misma animacion.
 */
final class SyringeHand {
    private static Method selfInjecting, ticks;
    private static boolean failed;

    private static void init() {
        if (selfInjecting != null || failed) return;
        try {
            Class<?> c = Class.forName("com.chromeware.client.humanity.SyringeAnimation");
            selfInjecting = c.getDeclaredMethod("selfInjecting", AbstractClientPlayer.class);
            ticks = c.getDeclaredMethod("ticks", AbstractClientPlayer.class, float.class);
            selfInjecting.setAccessible(true);
            ticks.setAccessible(true);
        } catch (Throwable t) {
            failed = true;
            LogUtils.getLogger().error("[chromeware_psychosis] no se pudo enganchar la animacion de la jeringa de Chromeware", t);
        }
    }

    private static boolean syringe(ItemStack s) {
        return s.getItem() instanceof com.chromeware.humanity.ImmunosuppressantItem
                || s.getItem() instanceof com.chromeware.humanity.EmptySyringeItem;
    }

    private static float smooth(float x) {
        float c = Mth.clamp(x, 0f, 1f);
        return c * c * (3f - 2f * c);
    }

    static void render(RenderHandEvent e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        init();
        if (failed) return;
        InteractionHand h = syringe(p.getMainHandItem()) ? InteractionHand.MAIN_HAND
                : syringe(p.getOffhandItem()) ? InteractionHand.OFF_HAND : null;
        if (h == null || e.getHand() != h) return;
        try {
            if (!(Boolean) selfInjecting.invoke(null, p)) return;
            float t = (Float) ticks.invoke(null, p, e.getPartialTick());
            float f7 = smooth(t / 20f) * (1f - smooth((t - 80f) / 20f));
            float f8 = smooth((t - 25f) / 10f) * (1f - smooth((t - 80f) / 8f));
            HumanoidArm arm = h == InteractionHand.MAIN_HAND ? p.getMainArm() : p.getMainArm().getOpposite();
            float sign = arm == HumanoidArm.RIGHT ? 1f : -1f;
            if (!(mc.gameRenderer.itemInHandRenderer instanceof FreeHands.ArmView view)) return;
            PoseStack ps = e.getPoseStack();
            ps.pushPose();
            // la mano que sostiene se acerca al centro y sube un poco (sin rotar: girar desde el origen la mandaba muy arriba)
            ps.translate(sign * -0.34f * f7, 0.30f * f7 - 0.04f * f8, 0f);
            view.chrome$renderImplantArm(new RenderHandEvent(h, ps, e.getMultiBufferSource(), e.getPackedLight(),
                    e.getPartialTick(), e.getInterpolatedPitch(), 0f, 0f, ItemStack.EMPTY), arm);
            ps.popPose();
        } catch (Throwable t) {
            failed = true;
            LogUtils.getLogger().error("[chromeware_psychosis] la mano de la jeringa en 1a persona se desactivo", t);
        }
    }

    private SyringeHand() {}
}
