package com.inkcore.domain.inkpreset.calc;

import com.inkcore.domain.inkpreset.model.ChannelZoneCoverage;
import com.inkcore.domain.inkpreset.model.PressGeometry;
import com.inkcore.domain.inkpreset.model.PresetSourceKind;
import com.inkcore.domain.inkpreset.model.SeparationChannelRaster;
import com.inkcore.domain.inkpreset.model.ZoneCoverageResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class ZoneCoverageCalculatorTest {

    @Test
    void solidBlack_allZonesNearOne_cmyNearZero() {
        int w = 160;
        int h = 40;
        float[] k = fill(w, h, 1f);
        float[] c = fill(w, h, 0f);
        ZoneCoverageResult result = ZoneCoverageCalculator.calculate(
                PresetSourceKind.ONE_BIT_TIFF,
                new PressGeometry(16, 520, 0, 0, 0, false),
                List.of(
                        channel("C", false, w, h, c),
                        channel("K", false, w, h, k)
                ),
                List.of()
        );
        ChannelZoneCoverage black = result.channels().stream()
                .filter(ch -> ch.channelKey().equals("K"))
                .findFirst()
                .orElseThrow();
        ChannelZoneCoverage cyan = result.channels().stream()
                .filter(ch -> ch.channelKey().equals("C"))
                .findFirst()
                .orElseThrow();
        for (double z : black.zoneCoverage01()) {
            assertThat(z).isCloseTo(1.0, within(0.02));
        }
        for (double z : cyan.zoneCoverage01()) {
            assertThat(z).isCloseTo(0.0, within(0.02));
        }
        assertThat(result.sourceKind()).isEqualTo(PresetSourceKind.ONE_BIT_TIFF);
        assertThat(result.warnings()).isEmpty();
    }

    @Test
    void horizontalGradient_coverageIncreasesByZone() {
        int w = 160;
        int h = 20;
        float[] data = new float[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                data[y * w + x] = x / (float) (w - 1);
            }
        }
        ZoneCoverageResult result = ZoneCoverageCalculator.calculate(
                PresetSourceKind.CIP3_PPF,
                new PressGeometry(16, 520, 0, 0, 0, false),
                List.of(channel("K", false, w, h, data)),
                List.of()
        );
        double[] zones = result.channels().get(0).zoneCoverage01();
        for (int i = 1; i < zones.length; i++) {
            assertThat(zones[i]).isGreaterThanOrEqualTo(zones[i - 1] - 0.02);
        }
        assertThat(zones[0]).isLessThan(0.15);
        assertThat(zones[15]).isGreaterThan(0.85);
    }

    @Test
    void blockOnlyInFirstFourZones_otherZonesNearZero() {
        int w = 160;
        int h = 20;
        float[] data = new float[w * h];
        int limit = w * 4 / 16; // first 4 of 16 zones
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < limit; x++) {
                data[y * w + x] = 1f;
            }
        }
        ZoneCoverageResult result = ZoneCoverageCalculator.calculate(
                PresetSourceKind.ONE_BIT_TIFF,
                new PressGeometry(16, 520, 0, 0, 0, false),
                List.of(channel("K", false, w, h, data)),
                List.of()
        );
        double[] zones = result.channels().get(0).zoneCoverage01();
        for (int i = 0; i < 4; i++) {
            assertThat(zones[i]).isGreaterThan(0.9);
        }
        for (int i = 4; i < 16; i++) {
            assertThat(zones[i]).isLessThan(0.05);
        }
    }

    @Test
    void pdfBoxSource_addsRipWarning() {
        int w = 16;
        int h = 8;
        ZoneCoverageResult result = ZoneCoverageCalculator.calculate(
                PresetSourceKind.PDF_BOX,
                PressGeometry.gtoVp52Defaults(),
                List.of(channel("K", false, w, h, fill(w, h, 0.5f))),
                List.of()
        );
        assertThat(result.warnings().stream().anyMatch(s -> s.contains("PDFBox"))).isTrue();
    }

    @Test
    void reverseZoneOrder_swapsFirstAndLast() {
        int w = 160;
        int h = 10;
        float[] data = new float[w * h];
        int limit = w / 16;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < limit; x++) {
                data[y * w + x] = 1f;
            }
        }
        ZoneCoverageResult normal = ZoneCoverageCalculator.calculate(
                PresetSourceKind.ONE_BIT_TIFF,
                new PressGeometry(16, 520, 0, 0, 0, false),
                List.of(channel("K", false, w, h, data)),
                List.of()
        );
        ZoneCoverageResult reversed = ZoneCoverageCalculator.calculate(
                PresetSourceKind.ONE_BIT_TIFF,
                new PressGeometry(16, 520, 0, 0, 0, true),
                List.of(channel("K", false, w, h, data)),
                List.of()
        );
        assertThat(normal.channels().get(0).zoneCoverage01()[0]).isGreaterThan(0.9);
        assertThat(reversed.channels().get(0).zoneCoverage01()[15]).isGreaterThan(0.9);
        assertThat(reversed.zone1OnOperatorLeft()).isFalse();
    }

    @Test
    void gripperMargin_excludesInkOnlyInLeadingStrip() {
        // Pliego 520×520 mm en 100×100 px → 1 px = 5,2 mm. Pinza 52 mm ≈ 10 px.
        int w = 100;
        int h = 100;
        float[] data = new float[w * h];
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < w; x++) {
                data[y * w + x] = 1f; // solo en franja de pinza
            }
        }
        ZoneCoverageResult withoutGripper = ZoneCoverageCalculator.calculate(
                PresetSourceKind.ONE_BIT_TIFF,
                new PressGeometry(10, 520, 0, 0, 0, false),
                List.of(channel("K", false, w, h, data)),
                List.of()
        );
        ZoneCoverageResult withGripper = ZoneCoverageCalculator.calculate(
                PresetSourceKind.ONE_BIT_TIFF,
                new PressGeometry(10, 520, 52, 0, 0, false),
                List.of(channel("K", false, w, h, data)),
                List.of()
        );
        assertThat(withoutGripper.channels().get(0).globalMean01()).isGreaterThan(0.08);
        assertThat(withGripper.channels().get(0).globalMean01()).isLessThan(0.01);
        assertThat(withGripper.warnings().stream().anyMatch(s -> s.contains("Área útil CPC"))).isTrue();
    }

    @Test
    void sideMargin_shrinksUsableBandSymmetrically() {
        int w = 100;
        int h = 20;
        // side 52 mm con usable 520 → total 624; cada lado ≈ 8,3 % → ~8 px
        var band = ZoneCoverageCalculator.usableBand(
                w, new PressGeometry(16, 520, 0, 52, 0, false)
        );
        assertThat(band.x0()).isGreaterThan(0);
        assertThat(band.x1()).isLessThan(w);
        assertThat(band.x0()).isEqualTo(w - band.x1());
    }

    private static float[] fill(int w, int h, float v) {
        float[] a = new float[w * h];
        java.util.Arrays.fill(a, v);
        return a;
    }

    private static SeparationChannelRaster channel(
            String key, boolean spot, int w, int h, float[] data
    ) {
        return new SeparationChannelRaster(key, key, spot, w, h, data);
    }
}
