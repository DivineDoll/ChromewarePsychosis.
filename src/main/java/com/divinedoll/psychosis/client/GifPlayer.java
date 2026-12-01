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
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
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
    private static final int MAX_WIDTH = 640, MAX_FRAMES = 200;

    private record Frame(ResourceLocation tex, int ms) {}

    private static List<Frame> frames = List.of();
    private static boolean loaded;
    private static int total, texW, texH;
    private static long start = -1;

    static void play() {
        if (!loaded) load();
        if (frames.isEmpty()) return;
        start = Util.getMillis();
    }

    static void render(GuiGraphics g) {
        if (start < 0 || frames.isEmpty()) return;
        long el = Util.getMillis() - start;
        if (el >= total) { start = -1; return; }
        Frame cur = frames.get(frames.size() - 1);
        int acc = 0;
        for (Frame f : frames) {
            acc += f.ms();
            if (el < acc) { cur = f; break; }
        }
        float alpha = Math.min(1f, (total - el) / 300f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(1f, 1f, 1f, alpha);
        g.blit(cur.tex(), 0, 0, g.guiWidth(), g.guiHeight(), 0f, 0f, texW, texH, texW, texH);
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }

    private static void load() {
        loaded = true;
        Minecraft mc = Minecraft.getInstance();
        Optional<Resource> res = mc.getResourceManager().getResource(GIF);
        if (res.isEmpty()) {
            LOG.warn("[chromeware_psychosis] No hay GIF en {} (el Sandevistan no mostrara animacion)", GIF);
            return;
        }
        try (InputStream in = res.get().open(); ImageInputStream iis = ImageIO.createImageInputStream(in)) {
            ImageReader r = ImageIO.getImageReadersByFormatName("gif").next();
            r.setInput(iis, false);
            int n = Math.min(r.getNumImages(true), MAX_FRAMES);

            IIOMetadataNode sroot = (IIOMetadataNode) r.getStreamMetadata().getAsTree("javax_imageio_gif_stream_1.0");
            IIOMetadataNode lsd = (IIOMetadataNode) sroot.getElementsByTagName("LogicalScreenDescriptor").item(0);
            int W = Integer.parseInt(lsd.getAttribute("logicalScreenWidth"));
            int H = Integer.parseInt(lsd.getAttribute("logicalScreenHeight"));
            float scale = Math.min(1f, MAX_WIDTH / (float) W);
            texW = Math.max(1, Math.round(W * scale));
            texH = Math.max(1, Math.round(H * scale));

            BufferedImage canvas = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
            BufferedImage backup = null;
            String prevDisposal = "none";
            Rectangle prevRect = new Rectangle();
            List<Frame> out = new ArrayList<>();
            total = 0;

            for (int i = 0; i < n; i++) {
                BufferedImage img = r.read(i);
                IIOMetadataNode root = (IIOMetadataNode) r.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");
                IIOMetadataNode d = (IIOMetadataNode) root.getElementsByTagName("ImageDescriptor").item(0);
                int x = Integer.parseInt(d.getAttribute("imageLeftPosition"));
                int y = Integer.parseInt(d.getAttribute("imageTopPosition"));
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

                out.add(toFrame(canvas, i, delay));
                total += delay;
                prevDisposal = disposal;
                prevRect = new Rectangle(x, y, img.getWidth(), img.getHeight());
            }
            r.dispose();
            frames = out;
        } catch (Exception ex) {
            LOG.error("[chromeware_psychosis] No se pudo leer el GIF del Sandevistan", ex);
            frames = List.of();
        }
    }

    private static Frame toFrame(BufferedImage canvas, int index, int delay) {
        BufferedImage scaled = new BufferedImage(texW, texH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = scaled.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(canvas, 0, 0, texW, texH, null);
        g.dispose();

        NativeImage ni = new NativeImage(texW, texH, false);
        for (int yy = 0; yy < texH; yy++) {
            for (int xx = 0; xx < texW; xx++) {
                int argb = scaled.getRGB(xx, yy);
                int a = argb >>> 24, rr = (argb >> 16) & 0xFF, gg = (argb >> 8) & 0xFF, bb = argb & 0xFF;
                ni.setPixelRGBA(xx, yy, (a << 24) | (bb << 16) | (gg << 8) | rr);
            }
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(PsychosisAddon.MODID, "gif/frame_" + index);
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(ni));
        return new Frame(id, delay);
    }

    private GifPlayer() {}
}
