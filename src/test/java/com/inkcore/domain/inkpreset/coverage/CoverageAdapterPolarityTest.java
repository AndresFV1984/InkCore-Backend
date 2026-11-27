package com.inkcore.domain.inkpreset.coverage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.awt.image.WritableRaster;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class CoverageAdapterPolarityTest {

    @Test
    void eightBitDarkInkPolarity_fullInkWhenSampleZero() {
        // Fondo claro (255) = sin tinta; oscuro (0) = 100 % tinta.
        float ink = EightBitRasterCoverageAdapter.sampleToCoverage01("C", 1, 0, true);
        float paper = EightBitRasterCoverageAdapter.sampleToCoverage01("C", 2, 255, true);
        float mid = EightBitRasterCoverageAdapter.sampleToCoverage01("C", 3, 127.5, true);
        assertThat(ink).isCloseTo(1.0f, within(1e-5f));
        assertThat(paper).isCloseTo(0.0f, within(1e-5f));
        assertThat(mid).isCloseTo(0.5f, within(0.01f));
    }

    @Test
    void eightBitLightInkPolarity_fullInkWhenSample255() {
        float ink = EightBitRasterCoverageAdapter.sampleToCoverage01("M", 1, 255, false);
        float paper = EightBitRasterCoverageAdapter.sampleToCoverage01("M", 2, 0, false);
        assertThat(ink).isCloseTo(1.0f, within(1e-5f));
        assertThat(paper).isCloseTo(0.0f, within(1e-5f));
    }

    @Test
    void oneBitZoneMeans_halfInkInFirstHalfOfZones() {
        int w = 16;
        int h = 4;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_GRAY);
        WritableRaster raster = img.getRaster();
        // Mitad izquierda tinta (0), derecha papel (255) — ImageIO-style 0/255.
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                raster.setSample(x, y, 0, x < w / 2 ? 0 : 255);
            }
        }
        double[] means = OneBitTiffCoverageAdapter.zoneMeansFromRaster(
                "K", raster, w, h, 4, true
        );
        assertThat(means[0]).isCloseTo(1.0, within(1e-9));
        assertThat(means[1]).isCloseTo(1.0, within(1e-9));
        assertThat(means[2]).isCloseTo(0.0, within(1e-9));
        assertThat(means[3]).isCloseTo(0.0, within(1e-9));
    }

    @Test
    void tiffsepAdapter_readsSynthetic8BitSeparation(@TempDir Path dir) throws Exception {
        // 8 zonas: primeras 4 a 25% tinta (reflectancia 191 ≈ 0.75 → ink 0.25 con dark),
        // últimas 4 papel (255).
        BufferedImage img = new BufferedImage(8, 2, BufferedImage.TYPE_BYTE_GRAY);
        WritableRaster raster = img.getRaster();
        for (int y = 0; y < 2; y++) {
            for (int x = 0; x < 8; x++) {
                raster.setSample(x, y, 0, x < 4 ? 191 : 255);
            }
        }
        Path cyan = dir.resolve("sep.Cyan.png");
        ImageIO.write(img, "png", cyan.toFile());

        GhostscriptTiffsepCoverageSource source = new GhostscriptTiffsepCoverageSource(8);
        CoverageSheet sheet = source.load(dir);
        assertThat(sheet.separations()).hasSize(1);
        SeparationCoverage sep = sheet.separations().get(0);
        assertThat(sep.channelKey()).isEqualTo("C");
        for (int z = 0; z < 4; z++) {
            assertThat(sep.coverage01()[z]).isCloseTo(0.25, within(0.02));
        }
        for (int z = 4; z < 8; z++) {
            assertThat(sep.coverage01()[z]).isCloseTo(0.0, within(0.02));
        }
    }

    @Test
    void hdmSyntheticSource_declaredPercentScale() {
        assertThat(new SyntheticHdmPpfCoverageSource().declaredScale())
                .isEqualTo(DeclaredCoverageScale.PERCENT_0_100);
        assertThat(EightBitRasterCoverageAdapter.declaredScale())
                .isEqualTo(DeclaredCoverageScale.UINT8_0_255);
        assertThat(OneBitTiffCoverageAdapter.declaredScale())
                .isEqualTo(DeclaredCoverageScale.FRACTION_0_1);
        assertThat(new GhostscriptTiffsepCoverageSource(16).declaredScale())
                .isEqualTo(DeclaredCoverageScale.UINT8_0_255);
    }
}
