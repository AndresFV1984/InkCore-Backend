package com.inkcore.infrastructure.out.inkpreset;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.awt.image.DataBufferInt;
import java.awt.image.IndexColorModel;
import java.awt.image.Raster;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;

/**
 * Miniatura de TIFF 1-bit CTP (PNG).
 * Polaridad del PNG: papel claro + tinta oscura (canónica CTP).
 * La UI invierte la vista (fondo negro / bits a imprimir en claro).
 * <p>
 * El downsample usa <strong>cobertura por bloque → gris</strong> (no OR binario):
 * el tramado AM/FM de separaciones de proceso se ve como la imagen, no como un
 * mar de puntos al hacer zoom. Recorte opcional ({@code region}) para detalle local.
 */
public final class OneBitTiffPreviewRenderer {

    /** Miniatura de card (rápida). */
    static final int MAX_PREVIEW_EDGE_PX = 960;

    /** Inspección en grande (nitidez final; la UI puede pintar 2048 primero). */
    static final int MAX_INSPECT_EDGE_PX = 4096;

    static final int MIN_EDGE_PX = 240;
    static final int ABS_MAX_EDGE_PX = 4096;

    /** Papel / no imprimible (claro en el PNG; la UI lo muestra negro). */
    private static final int PAPER_RGB = 0xFFFFFF;
    /** Tinta / bits a imprimir (oscuro en el PNG; la UI lo muestra claro). */
    private static final int INK_RGB = 0x000000;

    /**
     * Región normalizada [0,1] sobre el TIFF nativo (antes de rotar en UI).
     */
    public record NormalizedRegion(double x, double y, double w, double h) {
        public NormalizedRegion clamped() {
            double nx = clamp01(x);
            double ny = clamp01(y);
            double nw = Math.max(1e-4, Math.min(1.0 - nx, w));
            double nh = Math.max(1e-4, Math.min(1.0 - ny, h));
            return new NormalizedRegion(nx, ny, nw, nh);
        }

        private static double clamp01(double v) {
            if (Double.isNaN(v) || v < 0) return 0;
            if (v > 1) return 1;
            return v;
        }
    }

    private OneBitTiffPreviewRenderer() {
    }

    public static byte[] renderPng(InputStream input, int pageIndexZeroBased) throws Exception {
        return renderJpeg(input, pageIndexZeroBased, MAX_PREVIEW_EDGE_PX);
    }

    public static byte[] renderJpeg(InputStream input, int pageIndexZeroBased) throws Exception {
        return renderJpeg(input, pageIndexZeroBased, MAX_PREVIEW_EDGE_PX);
    }

    public static byte[] renderJpeg(InputStream input, int pageIndexZeroBased, int maxEdgePx)
            throws Exception {
        return renderJpeg(input, pageIndexZeroBased, maxEdgePx, null);
    }

    public static byte[] renderJpeg(
            InputStream input,
            int pageIndexZeroBased,
            int maxEdgePx,
            NormalizedRegion region
    ) throws Exception {
        // Multipart InputStream suele no ser seekable: materializar en memoria (TIFF CTP ~1–2 MB).
        byte[] bytes = input.readAllBytes();
        return renderJpeg(bytes, pageIndexZeroBased, maxEdgePx, region);
    }

    public static byte[] renderJpeg(Path tiffFile, int pageIndexZeroBased) throws Exception {
        return renderJpeg(tiffFile, pageIndexZeroBased, MAX_PREVIEW_EDGE_PX);
    }

    public static byte[] renderJpeg(Path tiffFile, int pageIndexZeroBased, int maxEdgePx)
            throws Exception {
        return renderJpeg(tiffFile, pageIndexZeroBased, maxEdgePx, null);
    }

    public static byte[] renderJpeg(
            Path tiffFile,
            int pageIndexZeroBased,
            int maxEdgePx,
            NormalizedRegion region
    ) throws Exception {
        long size = Files.size(tiffFile);
        if (size > 0 && size <= 12L * 1024 * 1024) {
            return renderJpeg(Files.newInputStream(tiffFile), pageIndexZeroBased, maxEdgePx, region);
        }
        try (ImageInputStream iis = ImageIO.createImageInputStream(tiffFile.toFile())) {
            if (iis == null) {
                throw new IllegalArgumentException("No se pudo abrir el TIFF");
            }
            return renderFromImageInput(iis, pageIndexZeroBased, maxEdgePx, region);
        }
    }

    public static byte[] renderJpeg(byte[] tiffBytes, int pageIndexZeroBased) throws Exception {
        return renderJpeg(tiffBytes, pageIndexZeroBased, MAX_PREVIEW_EDGE_PX);
    }

    public static byte[] renderJpeg(byte[] tiffBytes, int pageIndexZeroBased, int maxEdgePx)
            throws Exception {
        return renderJpeg(tiffBytes, pageIndexZeroBased, maxEdgePx, null);
    }

    public static byte[] renderJpeg(
            byte[] tiffBytes,
            int pageIndexZeroBased,
            int maxEdgePx,
            NormalizedRegion region
    ) throws Exception {
        try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(tiffBytes))) {
            if (iis == null) {
                throw new IllegalArgumentException("No se pudo abrir el TIFF");
            }
            return renderFromImageInput(iis, pageIndexZeroBased, maxEdgePx, region);
        }
    }

    public static int clampMaxEdge(Integer requested) {
        if (requested == null || requested < MIN_EDGE_PX) {
            return MAX_PREVIEW_EDGE_PX;
        }
        return Math.min(ABS_MAX_EDGE_PX, requested);
    }

    private static byte[] renderFromImageInput(
            ImageInputStream iis,
            int pageIndexZeroBased,
            int maxEdgePx,
            NormalizedRegion region
    ) throws Exception {
        int targetEdge = clampMaxEdge(maxEdgePx);
        // Decode un poco por encima del borde final → coverage más limpio (más nítido al bajar).
        int decodeEdge = Math.min(
                ABS_MAX_EDGE_PX,
                Math.max(targetEdge, (int) Math.round(targetEdge * 1.25))
        );

        Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
        if (!readers.hasNext()) {
            throw new IllegalArgumentException("No hay lector ImageIO para este TIFF");
        }
        ImageReader reader = readers.next();
        try {
            reader.setInput(iis, true, true);
            int page = Math.max(0, pageIndexZeroBased);
            int nativeW;
            int nativeH;
            try {
                nativeW = reader.getWidth(page);
                nativeH = reader.getHeight(page);
            } catch (IndexOutOfBoundsException ex) {
                page = 0;
                nativeW = reader.getWidth(0);
                nativeH = reader.getHeight(0);
            }

            ImageReadParam param = reader.getDefaultReadParam();
            int srcW = nativeW;
            int srcH = nativeH;
            if (region != null) {
                NormalizedRegion r = region.clamped();
                int rx = (int) Math.floor(r.x() * nativeW);
                int ry = (int) Math.floor(r.y() * nativeH);
                int rw = Math.max(1, (int) Math.ceil(r.w() * nativeW));
                int rh = Math.max(1, (int) Math.ceil(r.h() * nativeH));
                if (rx + rw > nativeW) rw = nativeW - rx;
                if (ry + rh > nativeH) rh = nativeH - ry;
                if (rw < 1 || rh < 1) {
                    throw new IllegalArgumentException("Región de vista previa fuera de la plancha");
                }
                param.setSourceRegion(new Rectangle(rx, ry, rw, rh));
                srcW = rw;
                srcH = rh;
            }

            int subsample = previewSubsample(srcW, srcH, decodeEdge);
            if (subsample > 1) {
                param.setSourceSubsampling(subsample, subsample, 0, 0);
            }

            BufferedImage decoded = reader.read(page, param);
            BufferedImage rgb = toPaperWhiteInkBlack(decoded);
            // Cobertura→gris: el tramado se lee como imagen; OR binario solo dejaba puntos.
            BufferedImage scaled = fitMaxEdgeCoverageGray(rgb, targetEdge);
            return writePng(scaled);
        } finally {
            reader.dispose();
        }
    }

    static int previewSubsample(int width, int height, int decodeEdgePx) {
        int maxEdge = Math.max(width, height);
        if (maxEdge <= decodeEdgePx) {
            return 1;
        }
        int subsample = (int) Math.ceil(maxEdge / (double) decodeEdgePx);
        return Math.max(1, subsample);
    }

    /** @deprecated Usar {@link #previewSubsample(int, int, int)}. */
    static int previewSubsample(int width, int height) {
        return previewSubsample(width, height, MAX_PREVIEW_EDGE_PX * 2);
    }

    /**
     * Papel blanco + tinta negra. Corrige WhiteIsZero / raster invertido.
     * Si la “tinta” queda como mayoría, invierte (cobertura CTP suele ser minoría).
     */
    private static BufferedImage toPaperWhiteInkBlack(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        byte[] srcPix = extractLumaBytes(src, w, h);
        boolean inkIfDark = resolveInkIfDark(srcPix, w, h);

        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        int[] dst = ((DataBufferInt) out.getRaster().getDataBuffer()).getData();
        int n = Math.min(srcPix.length, dst.length);
        int inkCount = 0;
        for (int i = 0; i < n; i++) {
            boolean dark = (srcPix[i] & 0xFF) < 128;
            boolean isInk = inkIfDark ? dark : !dark;
            if (isInk) {
                inkCount++;
                dst[i] = INK_RGB;
            } else {
                dst[i] = PAPER_RGB;
            }
        }
        if (n > 0 && inkCount > (n * 55) / 100) {
            for (int i = 0; i < n; i++) {
                dst[i] = ((dst[i] & 0xFFFFFF) == INK_RGB) ? PAPER_RGB : INK_RGB;
            }
        }
        return out;
    }

    private static byte[] extractLumaBytes(BufferedImage src, int w, int h) {
        int type = src.getType();
        if (type == BufferedImage.TYPE_BYTE_GRAY
                && src.getRaster().getDataBuffer() instanceof DataBufferByte dbb
                && dbb.getData().length >= w * h) {
            return dbb.getData();
        }
        if (type == BufferedImage.TYPE_BYTE_BINARY) {
            return unpackBinary(src, w, h);
        }
        if (src.getColorModel() instanceof IndexColorModel
                && src.getRaster().getDataBuffer() instanceof DataBufferByte) {
            return unpackIndexedOrPacked(src, w, h);
        }
        BufferedImage gray = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D gGray = gray.createGraphics();
        try {
            gGray.drawImage(src, 0, 0, null);
        } finally {
            gGray.dispose();
        }
        return ((DataBufferByte) gray.getRaster().getDataBuffer()).getData();
    }

    private static byte[] unpackBinary(BufferedImage src, int w, int h) {
        byte[] out = new byte[w * h];
        Raster raster = src.getRaster();
        int i = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                out[i++] = (byte) (raster.getSample(x, y, 0) == 0 ? 0 : 255);
            }
        }
        return out;
    }

    private static byte[] unpackIndexedOrPacked(BufferedImage src, int w, int h) {
        BufferedImage gray = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = gray.createGraphics();
        try {
            g.drawImage(src, 0, 0, null);
        } finally {
            g.dispose();
        }
        return ((DataBufferByte) gray.getRaster().getDataBuffer()).getData();
    }

    private static boolean resolveInkIfDark(byte[] srcPix, int w, int h) {
        int darkBorder = 0;
        int totalBorder = 0;
        int step = Math.max(1, Math.min(w, h) / 48);

        for (int x = 0; x < w; x += step) {
            totalBorder += 2;
            if ((srcPix[x] & 0xFF) < 128) darkBorder++;
            if ((srcPix[(h - 1) * w + x] & 0xFF) < 128) darkBorder++;
        }
        for (int y = step; y < h - step; y += step) {
            totalBorder += 2;
            if ((srcPix[y * w] & 0xFF) < 128) darkBorder++;
            if ((srcPix[y * w + (w - 1)] & 0xFF) < 128) darkBorder++;
        }

        if (totalBorder > 0 && darkBorder > totalBorder * 0.55) {
            return false;
        }

        int darkAll = 0;
        int stepAll = Math.max(1, (w * h) / 20000);
        int sampled = 0;
        for (int i = 0; i < srcPix.length; i += stepAll) {
            sampled++;
            if ((srcPix[i] & 0xFF) < 128) darkAll++;
        }
        if (sampled > 0 && darkAll > sampled * 0.60) {
            return false;
        }
        return true;
    }

    /**
     * Downscale por cobertura: cada píxel destino = fracción de tinta del bloque.
     * Así el tramado de proceso se ve como la imagen (grises), no como puntos OR.
     * Líneas finas siguen visibles (cobertura baja → gris medio tras invert).
     */
    static BufferedImage fitMaxEdgeCoverageGray(BufferedImage src, int maxEdge) {
        int w = src.getWidth();
        int h = src.getHeight();
        int max = Math.max(w, h);
        if (max <= maxEdge) {
            return src;
        }
        int nw = Math.max(1, (int) Math.round(w * (maxEdge / (double) max)));
        int nh = Math.max(1, (int) Math.round(h * (maxEdge / (double) max)));
        int[] srcPix = ((DataBufferInt) src.getRaster().getDataBuffer()).getData();
        BufferedImage out = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_RGB);
        int[] dst = ((DataBufferInt) out.getRaster().getDataBuffer()).getData();

        for (int y = 0; y < nh; y++) {
            int y0 = (y * h) / nh;
            int y1 = Math.min(h, ((y + 1) * h) / nh);
            if (y1 <= y0) {
                y1 = Math.min(h, y0 + 1);
            }
            for (int x = 0; x < nw; x++) {
                int x0 = (x * w) / nw;
                int x1 = Math.min(w, ((x + 1) * w) / nw);
                if (x1 <= x0) {
                    x1 = Math.min(w, x0 + 1);
                }
                int ink = 0;
                int total = 0;
                for (int sy = y0; sy < y1; sy++) {
                    int row = sy * w;
                    for (int sx = x0; sx < x1; sx++) {
                        total++;
                        if ((srcPix[row + sx] & 0xFFFFFF) != PAPER_RGB) {
                            ink++;
                        }
                    }
                }
                double coverage = total == 0 ? 0 : ink / (double) total;
                // Gamma suave: pantallas claras no se pierden del todo.
                double boosted = Math.pow(coverage, 0.72);
                int g = (int) Math.round(255.0 * (1.0 - boosted));
                if (g < 0) g = 0;
                if (g > 255) g = 255;
                dst[y * nw + x] = (g << 16) | (g << 8) | g;
            }
        }
        return out;
    }

    /**
     * @deprecated Preferir {@link #fitMaxEdgeCoverageGray(BufferedImage, int)}.
     * Conservado por tests / callers internos que esperaban OR binario.
     */
    static BufferedImage fitMaxEdgeInkPreserve(BufferedImage src, int maxEdge) {
        return fitMaxEdgeCoverageGray(src, maxEdge);
    }

    /** PNG sin pérdida para mantener grises / #000 / #FFF exactos. */
    private static byte[] writePng(BufferedImage src) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(64 * 1024);
        if (!ImageIO.write(src, "png", baos)) {
            throw new IllegalStateException("No se pudo escribir la miniatura PNG");
        }
        return baos.toByteArray();
    }
}
