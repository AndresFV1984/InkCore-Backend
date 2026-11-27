package com.inkcore.infrastructure.out.inkpreset;

import com.inkcore.domain.inkpreset.coverage.DeclaredCoverageScale;
import com.inkcore.domain.inkpreset.model.SeparationChannelRaster;
import com.inkcore.domain.inkpreset.ports.out.PresetSeparationSourcePort.LoadOptions;
import com.inkcore.domain.inkpreset.ports.out.PresetSeparationSourcePort.LoadedSeparations;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.stream.ImageInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Diagnóstico local con TIFF CTP reales en Downloads (no corre en CI sin los archivos).
 */
class OneBitTiffRealFilesIT {

    private static final Path DOWNLOADS = Path.of(System.getProperty("user.home"), "Downloads");

    static boolean hasMontajeTiffs() {
        try (Stream<Path> stream = Files.list(DOWNLOADS)) {
            return stream.anyMatch(p -> {
                String n = p.getFileName().toString();
                return n.startsWith("1. montaje") && n.toLowerCase().endsWith(".tif");
            });
        } catch (Exception e) {
            return false;
        }
    }

    @Test
    @EnabledIf("hasMontajeTiffs")
    void loadsRealCtpSeparations_withCorrectChannelAndCoveragePolarity() throws Exception {
        OneBitTiffSeparationSource src = new OneBitTiffSeparationSource();
        LoadOptions opts = new LoadOptions(1, 72, DeclaredCoverageScale.PERCENT_0_100);

        try (Stream<Path> stream = Files.list(DOWNLOADS)) {
            List<Path> files = stream
                    .filter(p -> {
                        String n = p.getFileName().toString();
                        return n.startsWith("1. montaje") && n.toLowerCase().endsWith(".tif");
                    })
                    .sorted()
                    .toList();

            assertThat(files).hasSize(4);

            for (Path file : files) {
                System.out.println("\n=== " + file.getFileName() + " ===");
                dumpMetadata(file);

                LoadedSeparations loaded = src.load(file, opts);
                System.out.println("warnings=" + loaded.warnings());
                assertThat(loaded.channels()).hasSize(1);

                SeparationChannelRaster ch = loaded.channels().get(0);
                float[] cov = ch.coverage01();
                double sum = 0;
                for (float v : cov) {
                    sum += v;
                }
                double mean = sum / cov.length;
                System.out.println(
                        "channelKey=" + ch.channelKey()
                                + " display=" + ch.displayName()
                                + " spot=" + ch.spot()
                                + " raster=" + ch.widthPx() + "x" + ch.heightPx()
                                + " meanCoverage=" + String.format("%.4f (%.2f%%)", mean, mean * 100)
                );

                String name = file.getFileName().toString();
                if (name.contains("(C)")) {
                    assertThat(ch.channelKey()).isEqualTo("C");
                } else if (name.contains("(M)")) {
                    assertThat(ch.channelKey()).isEqualTo("M");
                } else if (name.contains("(Y)")) {
                    assertThat(ch.channelKey()).isEqualTo("Y");
                } else if (name.contains("(K)")) {
                    assertThat(ch.channelKey()).isEqualTo("K");
                }

                // Plancha CTP con arte: cobertura media debe ser > 0 y << 100% si polaridad ok.
                // Si polaridad está invertida, placas típicas salen ~90%+.
                assertThat(mean)
                        .as("cobertura media de %s (posible polaridad invertida)", name)
                        .isGreaterThan(0.001)
                        .isLessThan(0.55);
            }
        }
    }

    @Test
    @EnabledIf("hasMontajeTiffs")
    void sanitizedTempFileName_stillResolvesChannelFromImageDescription() throws Exception {
        OneBitTiffSeparationSource src = new OneBitTiffSeparationSource();
        LoadOptions opts = new LoadOptions(1, 72, DeclaredCoverageScale.PERCENT_0_100);

        Path original = DOWNLOADS.resolve("1. montaje entrega de resultados-M (C)00.TIF");
        assertThat(original).exists();

        // Misma sanitización que InkPresetApplicationService.createJob
        String sanitized = original.getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
        Path tmp = Files.createTempFile("inkpreset-", "-" + sanitized);
        try {
            Files.copy(original, tmp, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            System.out.println("tempName=" + tmp.getFileName());
            System.out.println("detectFromSanitizedTemp="
                    + OneBitTiffSeparationSource.detectProcessOrSpot(tmp.getFileName().toString()));

            // Sin nombre original: ImageDescription del TIFF debe resolver Cyan.
            LoadedSeparations fromMeta = src.load(tmp, opts);
            assertThat(fromMeta.channels().get(0).channelKey())
                    .as("ImageDescription Cyan vía metadatos TwelveMonkeys")
                    .isEqualTo("C");

            // Con nombre original (como createJob): también C aunque el temp esté sanitizado.
            LoadedSeparations fromOriginal = src.load(
                    tmp,
                    opts.withOriginalFileName(original.getFileName().toString())
            );
            SeparationChannelRaster ch = fromOriginal.channels().get(0);
            System.out.println("resolved channelKey=" + ch.channelKey() + " display=" + ch.displayName());
            assertThat(ch.channelKey()).isEqualTo("C");
            assertThat(ch.displayName()).isEqualTo("Cyan");
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    private static void dumpNode(org.w3c.dom.Node node, String indent) {
        if (node == null) {
            return;
        }
        StringBuilder sb = new StringBuilder(indent).append(node.getNodeName());
        if (node.hasAttributes()) {
            var attrs = node.getAttributes();
            for (int i = 0; i < attrs.getLength(); i++) {
                var a = attrs.item(i);
                sb.append(' ').append(a.getNodeName()).append('=').append(a.getNodeValue());
            }
        }
        String text = node.getNodeType() == org.w3c.dom.Node.TEXT_NODE ? node.getNodeValue() : null;
        if (text != null && !text.isBlank()) {
            sb.append(" text=").append(text.trim());
        }
        System.out.println(sb);
        for (org.w3c.dom.Node child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            dumpNode(child, indent + "  ");
        }
    }

    private static void dumpMetadata(Path file) throws Exception {
        try (ImageInputStream iis = ImageIO.createImageInputStream(Files.newInputStream(file))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                System.out.println("NO READER");
                return;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(iis, false, false);
                System.out.println("reader=" + reader.getClass().getName()
                        + " size=" + reader.getWidth(0) + "x" + reader.getHeight(0));
                IIOMetadata meta = reader.getImageMetadata(0);
                if (meta == null) {
                    System.out.println("metadata=null");
                    return;
                }
                for (String format : meta.getMetadataFormatNames()) {
                    System.out.println("metaFormat=" + format);
                    dumpNode(meta.getAsTree(format), "  ");
                }
            } finally {
                reader.dispose();
            }
        }
    }
}
