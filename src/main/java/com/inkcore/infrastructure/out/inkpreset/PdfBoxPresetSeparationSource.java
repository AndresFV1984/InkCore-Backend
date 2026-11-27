package com.inkcore.infrastructure.out.inkpreset;

import com.inkcore.domain.inkpreset.model.PresetSourceKind;
import com.inkcore.domain.inkpreset.model.SeparationChannelRaster;
import com.inkcore.domain.inkpreset.ports.out.PresetSeparationSourcePort;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Fallback PDF (prioridad 4): raster PDFBox + CMYK aproximado por UCR.
 * Spots: advertencia (usar TIFF/CIP3 del RIP para pantones zonales precisos).
 */
public final class PdfBoxPresetSeparationSource implements PresetSeparationSourcePort {

    @Override
    public PresetSourceKind kind() {
        return PresetSourceKind.PDF_BOX;
    }

    @Override
    public boolean supports(Path file, String contentTypeHint) {
        if (file == null) {
            return false;
        }
        String name = file.getFileName() == null ? "" : file.getFileName().toString().toLowerCase(Locale.ROOT);
        String ct = contentTypeHint == null ? "" : contentTypeHint.toLowerCase(Locale.ROOT);
        return name.endsWith(".pdf") || ct.contains("application/pdf");
    }

    @Override
    public LoadedSeparations load(Path file, LoadOptions options) throws Exception {
        List<String> warnings = new ArrayList<>();
        warnings.add("Fuente PDFBox (fallback): preferir 1-bit TIFF / CIP3 / JDF del RIP.");
        try (PDDocument doc = Loader.loadPDF(file.toFile())) {
            int pages = doc.getNumberOfPages();
            int pageIdx = Math.min(Math.max(options.pageOneBased(), 1), pages) - 1;
            PDPage page = doc.getPage(pageIdx);
            PDRectangle box = page.getTrimBox() != null ? page.getTrimBox() : page.getMediaBox();
            if (page.getTrimBox() == null) {
                warnings.add("TrimBox ausente: se usa MediaBox.");
            }
            PDFRenderer renderer = new PDFRenderer(doc);
            BufferedImage rgb = renderer.renderImageWithDPI(pageIdx, options.targetDpi(), ImageType.RGB);
            byte[] preview;
            try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                ImageIO.write(rgb, "png", baos);
                preview = baos.toByteArray();
            }
            List<SeparationChannelRaster> channels = rgbToCmykChannels(rgb);
            warnings.add(
                    "Conversión RGB→CMYK aproximada (UCR) para zonificado; "
                            + "no garantiza color. Pantones Separation no se zonifican aquí."
            );
            warnings.add(String.format(
                    Locale.ROOT,
                    "Página %d/%d · caja %.1fx%.1f pt",
                    pageIdx + 1, pages, box.getWidth(), box.getHeight()
            ));
            return new LoadedSeparations(
                    PresetSourceKind.PDF_BOX,
                    channels,
                    warnings,
                    Optional.of(preview)
            );
        }
    }

    /** Undercolor removal simple → 4 canales [0..1]. */
    static List<SeparationChannelRaster> rgbToCmykChannels(BufferedImage rgb) {
        int w = rgb.getWidth();
        int h = rgb.getHeight();
        float[] c = new float[w * h];
        float[] m = new float[w * h];
        float[] y = new float[w * h];
        float[] k = new float[w * h];
        for (int row = 0; row < h; row++) {
            for (int col = 0; col < w; col++) {
                int argb = rgb.getRGB(col, row);
                float r = ((argb >> 16) & 0xff) / 255f;
                float g = ((argb >> 8) & 0xff) / 255f;
                float b = (argb & 0xff) / 255f;
                float max = Math.max(r, Math.max(g, b));
                float kk = 1f - max;
                int i = row * w + col;
                if (kk >= 0.999f) {
                    c[i] = m[i] = y[i] = 0f;
                    k[i] = 1f;
                } else {
                    c[i] = (1f - r - kk) / (1f - kk);
                    m[i] = (1f - g - kk) / (1f - kk);
                    y[i] = (1f - b - kk) / (1f - kk);
                    k[i] = kk;
                }
            }
        }
        return List.of(
                new SeparationChannelRaster("C", "Cyan", false, w, h, c),
                new SeparationChannelRaster("M", "Magenta", false, w, h, m),
                new SeparationChannelRaster("Y", "Yellow", false, w, h, y),
                new SeparationChannelRaster("K", "Black", false, w, h, k)
        );
    }
}
