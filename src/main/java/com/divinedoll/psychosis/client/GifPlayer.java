package com.divinedoll.psychosis.client;

import com.divinedoll.psychosis.PsychosisAddon;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Optional;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageInputStream;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.Logger;

/**
 * Reproduce una vez, a pantalla completa, el GIF de assets/chromeware_psychosis/textures/gui/sandevistan.gif
 * cuando se activa el Sandevistan. Si el archivo no existe, no hace nada.
 */
final class GifPlayer {
    private static final Logger LOG = LogUtils.getLogger();
    private static final ResourceLocation GIF =
            ResourceLocation.fromNamespaceAndPath(PsychosisAddon.MODID, "textures/gui/sandevistan.gif");
    private static final int MAX_WIDTH = 480, MAX_FRAMES = 200;

    /** Fotogramas ya decodificados (ABGR listos para NativeImage), con su duracion en ms. */
    private record Decoded(int[][] pixels, int[] ms, int w, int h, int total) {}

    private static final ResourceLocation TEX =
            ResourceLocation.fromNamespaceAndPath(PsychosisAddon.MODID, "gif/current");

    private static volatile Decoded decoded;
    private static boolean started;
    private static DynamicTexture texture;
    private static int shown = -1;
    private static long start = -1;

    /** Decodifica el GIF en segundo plano (sin bloquear el juego); se llama una vez al entrar al mundo. */
    static void preload() {
        if (started) return;
        started = true;
        Minecraft mc = Minecraft.getInstance();
        Optional<Resource> res = mc.getResourceManager().getResource(GIF);
        if (res.isEmpty()) {
            LOG.warn("[chromeware_psychosis] No hay GIF en {} (el Sandevistan no mostrara animacion)", GIF);
            return;
        }
        byte[] data;
        try (InputStream in = res.get().open()) {
            data = in.readAllBytes();
        } catch (Exception ex) {
            LOG.error("[chromeware_psychosis] No se pudo leer el GIF del Sandevistan", ex);
            return;
        }
        Util.backgroundExecutor().execute(() -> {
            try {
                decoded = decode(data);
            } catch (Exception ex) {
                LOG.error("[chromeware_psychosis] No se pudo decodificar el GIF del Sandevistan", ex);
            }
        });
    }

    static void play() {
        if (!started) preload();
        if (decoded == null) return;
        start = Util.getMillis();
    }

    static void render(GuiGraphics g) {
        Decoded d = decoded;
        if (start < 0 || d == null) return;
        long el = Util.getMillis() - start;
        if (el >= d.total()) { stop(); return; }
        int idx = d.ms().length - 1, acc = 0;
        for (int i = 0; i < d.ms().length; i++) {
            acc += d.ms()[i];
            if (el < acc) { idx = i; break; }
        }
        if (texture == null) {
            texture = new DynamicTexture(new NativeImage(d.w(), d.h(), false));
            Minecraft.getInstance().getTextureManager().register(TEX, texture);
            shown = -1;
        }
        if (idx != shown) {
            // una sola textura: se sube solo el fotograma que toca
            NativeImage ni = texture.getPixels();
            if (ni != null) {
                int[] px = d.pixels()[idx];
                for (int y = 0; y < d.h(); y++) {
                    for (int x = 0; x < d.w(); x++) ni.setPixelRGBA(x, y, px[y * d.w() + x]);
                }
                texture.upload();
            }
            shown = idx;
        }
        float alpha = Math.min(1f, (d.total() - el) / 300f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(1f, 1f, 1f, alpha);
        g.blit(TEX, 0, 0, g.guiWidth(), g.guiHeight(), 0f, 0f, d.w(), d.h(), d.w(), d.h());
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }

    /** Termina la reproduccion y libera la textura de la GPU. */
    private static void stop() {
        start = -1;
        if (texture != null) {
            Minecraft.getInstance().getTextureManager().release(TEX);
            texture = null;
        }
        shown = -1;
    }

    static void reset() { stop(); }

    private static Decoded decode(byte[] data) throws Exception {
        try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
            ImageReader r = ImageIO.getImageReadersByFormatName("gif").next();
            r.setInput(iis, false);
            int n = Math.min(r.getNumImages(true), MAX_FRAMES);

            IIOMetadataNode sroot = (IIOMetadataNode) r.getStreamMetadata().getAsTree("javax_imageio_gif_stream_1.0");
            IIOMetadataNode lsd = (IIOMetadataNode) sroot.getElementsByTagName("LogicalScreenDescriptor").item(0);
            int W = Integer.parseInt(lsd.getAttribute("logicalScreenWidth"));
            int H = Integer.parseInt(lsd.getAttribute("logicalScreenHeight"));
            float scale = Math.min(1f, MAX_WIDTH / (float) W);
            int tw = Math.max(1, Math.round(W * scale));
            int th = Math.max(1, Math.round(H * scale));

            BufferedImage canvas = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
            BufferedImage backup = null;
            String prevDisposal = "none";
            Rectangle prevRect = new Rectangle();
            int[][] px = new int[n][];
            int[] ms = new int[n];
            int total = 0;

            for (int i = 0; i < n; i++) {
                BufferedImage img = r.read(i);
                IIOMetadataNode root = (IIOMetadataNode) r.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");
                IIOMetadataNode dsc = (IIOMetadataNode) root.getElementsByTagName("ImageDescriptor").item(0);
                int x = Integer.parseInt(dsc.getAttribute("imageLeftPosition"));
                int y = Integer.parseInt(dsc.getAttribute("imageTopPosition"));
                int delay = 100;
                String disposal = "none";
                IIOMetadataNode gce = (IIOMetadataNode) root.getElementsByTagName("GraphicControlExtension").item(0);
                if (gce != null) {
                    delay = Integer.parseInt(gce.getAttribute("delayTime")) * 10;
                    disposal = gce.getAttribute("disposalMethod");
                }
                if (delay < 20) delay = 100;

                Graphics2D g2 = canvas.createGraphics();
                if (prevDisposal.equals("restoreToBackgroundColor")) {
                    g2.setComposite(AlphaComposite.Clear);
                    g2.fillRect(prevRect.x, prevRect.y, prevRect.width, prevRect.height);
                    g2.setComposite(AlphaComposite.SrcOver);
                } else if (prevDisposal.equals("restoreToPrevious") && backup != null) {
                    g2.setComposite(AlphaComposite.Src);
                    g2.drawImage(backup, 0, 0, null);
                    g2.setComposite(AlphaComposite.SrcOver);
                }
                if (disposal.equals("restoreToPrevious")) {
                    backup = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D bg = backup.createGraphics();
                    bg.drawImage(canvas, 0, 0, null);
                    bg.dispose();
                }
                g2.drawImage(img, x, y, null);
                g2.dispose();

                px[i] = toAbgr(canvas, tw, th);
                ms[i] = delay;
                total += delay;
                prevDisposal = disposal;
                prevRect = new Rectangle(x, y, img.getWidth(), img.getHeight());
            }
            r.dispose();
            return new Decoded(px, ms, tw, th, total);
        }
    }

    private static int[] toAbgr(BufferedImage canvas, int tw, int th) {
        BufferedImage scaled = canvas;
        if (tw != canvas.getWidth() || th != canvas.getHeight()) {
            scaled = new BufferedImage(tw, th, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = scaled.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(canvas, 0, 0, tw, th, null);
            g.dispose();
        }
        int[] argb = scaled.getRGB(0, 0, tw, th, null, 0, tw);
        for (int i = 0; i < argb.length; i++) {
            int v = argb[i];
            argb[i] = (v & 0xFF00FF00) | ((v & 0xFF) << 16) | ((v >> 16) & 0xFF);
        }
        return argb;
    }

    private GifPlayer() {}
}
