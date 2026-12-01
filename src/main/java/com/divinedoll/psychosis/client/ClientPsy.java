package com.divinedoll.psychosis.client;

import com.chromeware.sandevistan.Sandevistan;
import com.divinedoll.psychosis.PetIllusionPayload;
import com.divinedoll.psychosis.PsyConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Estado y render del cliente: ilusion al matar a tu mascota + disparo del GIF del Sandevistan. */
public final class ClientPsy {
    private static int ticks;
    private static int illusionStart = -1;
    private static int illusionEnd = -1;
    private static Entity ghost;
    private static boolean wasSandevistan;
    private static boolean psycho;
    private static float psychoLevel;

    // ------------------------------------------------------------------ estado
    public static void startIllusion(PetIllusionPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        illusionStart = ticks;
        illusionEnd = ticks + p.ticks();
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(p.petType());
        ghost = type.create(mc.level);
        if (ghost != null) ghost.noPhysics = true;
    }

    public static void setPsycho(boolean on) { psycho = on; }

    static void reset() {
        psycho = false;
        psychoLevel = 0f;
        illusionStart = illusionEnd = -1;
        ghost = null;
        wasSandevistan = false;
        GifPlayer.reset();
    }

    static void tick() {
        ticks++;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.isPaused()) return;
        psychoLevel = Mth.clamp(psychoLevel + (psycho ? 1f : -1f) / 40f, 0f, 1f);
        if (ghost != null) ghost.tickCount++;
        if (illusionEnd >= 0 && ticks > illusionEnd) { illusionStart = illusionEnd = -1; ghost = null; }

        if (PsyConfig.SANDE_GIF.get()) {
            GifPlayer.preload();
            boolean active = Sandevistan.isActive(mc.player);
            if (active && !wasSandevistan) GifPlayer.play();
            wasSandevistan = active;
        }
    }

    /** 0..1: sube rapido, se mantiene y baja al final. */
    private static float intensity() {
        if (illusionEnd < 0) return 0f;
        float in = Mth.clamp((ticks - illusionStart) / 20f, 0f, 1f);
        float out = Mth.clamp((illusionEnd - ticks) / 60f, 0f, 1f);
        return Math.min(in, out);
    }

    // ------------------------------------------------------------------ camara
    static void cameraAngles(ViewportEvent.ComputeCameraAngles e) {
        float k = intensity();
        if (k <= 0f) return;
        float t = ticks + (float) e.getPartialTick();
        e.setRoll(e.getRoll() + (float) (Math.sin(t * 0.21) * 7.0 + Math.sin(t * 0.53) * 3.0) * k);
        e.setYaw(e.getYaw() + (float) (Math.sin(t * 0.37) * 2.5) * k);
        e.setPitch(e.getPitch() + (float) (Math.sin(t * 0.29) * 2.0) * k);
    }

    static void fov(ViewportEvent.ComputeFov e) {
        float k = intensity();
        if (k <= 0f) return;
        float t = ticks + (float) e.getPartialTick();
        e.setFOV(e.getFOV() + (Math.sin(t * 0.17) * 10.0 + Math.max(0.0, Math.sin(t * 0.9)) * 8.0) * k);
    }

    // ------------------------------------------------------------------ HUD
    static void renderLayer(GuiGraphics g, DeltaTracker dt) {
        GifPlayer.render(g);
        if (psychoLevel > 0f) { drawEyes(g, psychoLevel, true); return; }
        float k = intensity();
        if (k > 0f) drawEyes(g, k, false);
    }

    /** Los ojos de tu skin alrededor de la pantalla + viñeta roja. */
    private static void drawEyes(GuiGraphics g, float k, boolean full) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int w = g.guiWidth(), h = g.guiHeight();
        ResourceLocation skin = mc.player.getSkin().texture();

        int a = (int) (150 * k);
        g.fillGradient(0, 0, w, h / 3, (a << 24) | 0x400000, 0x00000000);
        g.fillGradient(0, h * 2 / 3, w, h, 0x00000000, (a << 24) | 0x400000);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RandomSource r = RandomSource.create(ticks / 5L * 7919L);
        int count = full ? 70 : 22;
        for (int i = 0; i < count; i++) {
            int scale = 3 + r.nextInt(6);            // pixeles de pantalla por pixel de skin
            int ew = 6 * scale, eh = 2 * scale;      // 6x2 px de la skin = los dos ojos
            int x, y;
            if (full) {
                x = r.nextInt(Math.max(1, w - ew));
                y = r.nextInt(Math.max(1, h - eh));
            } else switch (r.nextInt(4)) {
                case 0 -> { x = r.nextInt(Math.max(1, w - ew)); y = r.nextInt(Math.max(1, h / 6)); }
                case 1 -> { x = r.nextInt(Math.max(1, w - ew)); y = h - eh - r.nextInt(Math.max(1, h / 6)); }
                case 2 -> { x = r.nextInt(Math.max(1, w / 8)); y = r.nextInt(Math.max(1, h - eh)); }
                default -> { x = w - ew - r.nextInt(Math.max(1, w / 8)); y = r.nextInt(Math.max(1, h - eh)); }
            }
            float alpha = k * (0.35f + 0.65f * r.nextFloat());
            g.setColor(1f, 1f, 1f, alpha);
            // Cara frontal de la skin: (8,8)-(16,16). Fila de ojos: v=12, u=9..15.
            g.blit(skin, x, y, ew, eh, 9f, 12f, 6, 2, 64, 64);
        }
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }

    // ------------------------------------------------------------------ fantasma de la mascota
    static void renderGhost(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        if (ghost == null || illusionEnd < 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        float t = ticks + e.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (((int) (t / 3f)) % 7 == 0) return; // parpadeo

        Vec3 cam = e.getCamera().getPosition();
        float yaw = mc.player.getYRot() + (float) Math.sin(t * 0.03) * 35f;
        double rad = Math.toRadians(yaw + 90.0);
        double dist = 5.0 - 2.5 * Mth.clamp((ticks - illusionStart) / (float) Math.max(1, illusionEnd - illusionStart), 0f, 1f);
        Vec3 pos = mc.player.position().add(Math.cos(rad) * dist, 0, Math.sin(rad) * dist);

        float face = (float) Math.toDegrees(Math.atan2(mc.player.getZ() - pos.z, mc.player.getX() - pos.x)) - 90f;
        ghost.setPos(pos.x, pos.y, pos.z);
        ghost.setYRot(face);
        if (ghost instanceof LivingEntity le) { le.yBodyRot = face; le.yHeadRot = face; }

        var ps = e.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        ps.pushPose();
        mc.getEntityRenderDispatcher().render(ghost, pos.x - cam.x, pos.y - cam.y, pos.z - cam.z,
                face, 1.0f, ps, buffers, LightTexture.FULL_BRIGHT);
        ps.popPose();
        buffers.endBatch();
    }

    private ClientPsy() {}
}
