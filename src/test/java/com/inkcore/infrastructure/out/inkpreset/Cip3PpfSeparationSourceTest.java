package com.inkcore.infrastructure.out.inkpreset;

import com.inkcore.domain.inkpreset.coverage.CoverageNormalization;
import com.inkcore.domain.inkpreset.model.SeparationChannelRaster;
import com.inkcore.domain.inkpreset.ports.out.PresetSeparationSourcePort.LoadOptions;
import com.inkcore.domain.inkpreset.ports.out.PresetSeparationSourcePort.LoadedSeparations;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Cip3PpfSeparationSourceTest {

    private final Cip3PpfSeparationSource source = new Cip3PpfSeparationSource();

    @Test
    void rejectsRawPercent150WithClearMessage() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> Cip3PpfSeparationSource.toCoverage01DeclaredPercent("C", 3, 150)
        );
        String msg = ex.getMessage();
        assertTrue(msg.contains("separación='C'"), msg);
        assertTrue(msg.contains("zona=3"), msg);
        assertTrue(msg.contains("valorLeido=150"), msg);
    }

    @Test
    void rejectsRawPercentNegative5WithClearMessage() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> Cip3PpfSeparationSource.toCoverage01DeclaredPercent("M", 1, -5)
        );
        String msg = ex.getMessage();
        assertTrue(msg.contains("separación='M'"), msg);
        assertTrue(msg.contains("zona=1"), msg);
        assertTrue(msg.contains("valorLeido=-5"), msg);
    }

    @Test
    void accepts100_05WithinToleranceAndRejects101() {
        float accepted = Cip3PpfSeparationSource.toCoverage01DeclaredPercent("Y", 2, 100.05);
        assertEquals(1.0f, accepted, 1e-6f);

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> Cip3PpfSeparationSource.toCoverage01DeclaredPercent("Y", 2, 101)
        );
        assertTrue(ex.getMessage().contains("valorLeido=101"), ex.getMessage());
    }

    @Test
    void halfPercentInFileIsHalfPercentCoverageNotFifty() {
        float cov = Cip3PpfSeparationSource.toCoverage01DeclaredPercent("C", 1, 0.5);
        assertEquals(0.005f, cov, 1e-6f);
        assertEquals(0.5, cov * 100.0, 1e-6);
    }

    @Test
    void valuesAlreadyBetweenZeroAndOneStillTreatedAsPercentScale() {
        SeparationChannelRaster raster = Cip3PpfSeparationSource.percentZonesToRaster(
                "C",
                "C",
                false,
                new double[]{0.5, 0.25, 0.1, 0.0}
        );
        assertEquals(0.005f, raster.coverageAt(0, 0), 1e-6f);
        assertEquals(0.0025f, raster.coverageAt(1, 0), 1e-6f);
        assertEquals(0.001f, raster.coverageAt(2, 0), 1e-6f);
        assertEquals(0.0f, raster.coverageAt(3, 0), 1e-6f);
    }

    @Test
    void syntheticPpfRampUsesDeclaredPercentScale(@TempDir Path dir) throws Exception {
        Path ppf = dir.resolve("synthetic_ramp.ppf");
        String body = """
                CIP3BeginSeparation
                /CIP3InkName (Cyan) def
                /CIP3InkType /Process def
                /HDMZoneCoverageValue [ 5 10 15 20 25 30 35 40 45 50 55 60 65 70 75 80 ] def
                CIP3EndSeparation
                """;
        Files.writeString(ppf, body, StandardCharsets.ISO_8859_1);

        LoadedSeparations loaded = source.load(ppf, new LoadOptions(1, 72));
        assertEquals(1, loaded.channels().size());
        SeparationChannelRaster cyan = loaded.channels().get(0);
        assertEquals("C", cyan.channelKey());
        assertEquals("Cyan", cyan.displayName());
        for (int z = 0; z < 16; z++) {
            float expected = (5f + z * 5f) / 100f;
            assertEquals(expected, cyan.coverageAt(z, 0), 1e-5f, "zona " + (z + 1));
        }
    }

    @Test
    void syntheticPpfRejectsOutOfRangeZone(@TempDir Path dir) throws Exception {
        Path ppf = dir.resolve("bad_zone.ppf");
        Files.writeString(
                ppf,
                """
                CIP3BeginSeparation
                /CIP3InkName (Cyan) def
                /HDMZoneCoverageValue [ 10 20 150 30 ] def
                CIP3EndSeparation
                """,
                StandardCharsets.ISO_8859_1
        );
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> source.load(ppf, new LoadOptions(1, 72))
        );
        assertTrue(ex.getMessage().contains("zona=3"), ex.getMessage());
        assertTrue(ex.getMessage().contains("valorLeido=150"), ex.getMessage());
    }

    @Test
    void roundingToleranceConstantMatchesSharedNormalizer() {
        assertEquals(CoverageNormalization.ROUNDING_TOLERANCE, Cip3PpfSeparationSource.COVERAGE01_ROUNDING_TOLERANCE);
    }
}
