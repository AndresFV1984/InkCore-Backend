package com.inkcore.domain.inkpreset.coverage;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inkcore.domain.inkpreset.calc.InkKeyConverter;
import com.inkcore.domain.inkpreset.calc.InkKeyConverter.ConverterConfig;
import com.inkcore.domain.inkpreset.calc.InkKeyConverter.InkKeyResult;
import com.inkcore.domain.inkpreset.model.ChannelZoneCoverage;
import com.inkcore.domain.inkpreset.model.PresetSourceKind;
import com.inkcore.domain.inkpreset.model.ZoneCoverageResult;
import com.inkcore.infrastructure.out.inkpreset.Cip3PpfSeparationSource;
import com.inkcore.domain.inkpreset.ports.out.PresetSeparationSourcePort.LoadOptions;
import com.inkcore.domain.inkpreset.ports.out.PresetSeparationSourcePort.LoadedSeparations;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class TestPantoneAcceptanceTest {

    private static Path ppf;
    private static JsonNode expected;

    @BeforeAll
    static void loadFixtures() throws Exception {
        try (InputStream ppfIn = TestPantoneAcceptanceTest.class.getResourceAsStream(
                "/inkpreset/test_pantone.ppf");
             InputStream jsonIn = TestPantoneAcceptanceTest.class.getResourceAsStream(
                     "/inkpreset/test_pantone_expected.json")) {
            assertThat(ppfIn).as("test_pantone.ppf").isNotNull();
            assertThat(jsonIn).as("test_pantone_expected.json").isNotNull();
            ppf = Files.createTempFile("test_pantone-", ".ppf");
            Files.write(ppf, ppfIn.readAllBytes());
            expected = new ObjectMapper().readTree(jsonIn);
        }
    }

    @Test
    void readsCoveragesAndPantoneNameAgainstExpectedJson() throws Exception {
        Cip3PpfSeparationSource source = new Cip3PpfSeparationSource();
        LoadedSeparations loaded = source.load(ppf, LoadOptions.defaults());
        assertThat(loaded.directZoneCoverages()).isPresent();
        List<ChannelZoneCoverage> channels = loaded.directZoneCoverages().get();

        assertThat(channels).hasSize(5);

        for (JsonNode sepExp : expected.get("separations")) {
            String name = sepExp.get("name").asText();
            String key = sepExp.get("channelKey").asText();
            boolean spot = "Spot".equalsIgnoreCase(sepExp.get("type").asText());
            ChannelZoneCoverage ch = channels.stream()
                    .filter(c -> c.channelKey().equals(key) || c.displayName().equals(name))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("Missing separation " + name));

            assertThat(ch.displayName()).isEqualTo(name);
            assertThat(ch.spot()).isEqualTo(spot);
            JsonNode pct = sepExp.get("coveragePercent");
            assertThat(ch.zones()).isEqualTo(pct.size());
            for (int z = 0; z < pct.size(); z++) {
                double expectedPct = pct.get(z).asDouble();
                double actualPct = ch.zoneCoverage01()[z] * 100.0;
                assertThat(actualPct)
                        .as("%s zona %d", name, z + 1)
                        .isCloseTo(expectedPct, within(1e-9));
            }
        }

        ChannelZoneCoverage pantone = channels.stream()
                .filter(ChannelZoneCoverage::spot)
                .findFirst()
                .orElseThrow();
        assertThat(pantone.displayName()).isEqualTo("PANTONE 485 C");
        assertThat(pantone.channelKey()).isEqualTo("PANTONE 485 C");
    }

    @Test
    void halfPercentStaysHalfPercentNotFifty() {
        double cov = CoverageNormalization.toCoverage01(
                "C", 1, 0.5, DeclaredCoverageScale.PERCENT_0_100
        );
        assertThat(cov * 100.0).isCloseTo(0.5, within(1e-12));
        assertThat(cov).isCloseTo(0.005, within(1e-12));
    }

    @Test
    void rejectsOutOfRangePercentValues() {
        assertThatThrownBy(() -> CoverageNormalization.toCoverage01(
                "C", 3, 150, DeclaredCoverageScale.PERCENT_0_100
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("valorLeido=150")
                .hasMessageContaining("zona=3");

        assertThatThrownBy(() -> CoverageNormalization.toCoverage01(
                "M", 1, -5, DeclaredCoverageScale.PERCENT_0_100
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("valorLeido=-5");

        double ok = CoverageNormalization.toCoverage01(
                "Y", 2, 100.05, DeclaredCoverageScale.PERCENT_0_100
        );
        assertThat(ok).isEqualTo(1.0);

        assertThatThrownBy(() -> CoverageNormalization.toCoverage01(
                "Y", 2, 101, DeclaredCoverageScale.PERCENT_0_100
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("valorLeido=101");
    }

    @Test
    void valuesBetweenZeroAndOneStillPercentScale() {
        // Sin heurística por máximo: 0.5 en archivo = 0.5 %, no 50 %.
        double cov = CoverageNormalization.toCoverage01(
                "C", 1, 0.5, DeclaredCoverageScale.PERCENT_0_100
        );
        assertThat(cov).isEqualTo(0.005);
    }

    @Test
    void missingHdmKeyWarnsAndDoesNotInvent100() throws Exception {
        Path bad = Files.createTempFile("missing-hdm-", ".ppf");
        Files.writeString(bad, """
                CIP3BeginSeparation
                /CIP3InkName (Cyan) def
                /CIP3InkType /Process def
                CIP3EndSeparation
                CIP3BeginSeparation
                /CIP3InkName (Magenta) def
                /CIP3InkType /Process def
                /HDMZoneCoverageValue [ 10 10 10 10 10 10 10 10 10 10 10 10 10 10 10 10 ] def
                CIP3EndSeparation
                """);
        Cip3PpfSeparationSource source = new Cip3PpfSeparationSource();
        LoadedSeparations loaded = source.load(bad, LoadOptions.defaults());
        assertThat(loaded.directZoneCoverages().orElseThrow()).hasSize(1);
        assertThat(loaded.directZoneCoverages().get().get(0).channelKey()).isEqualTo("M");
        assertThat(loaded.warnings().stream().anyMatch(w ->
                w.contains("Sin datos de cobertura") && w.contains("Cyan")
        )).isTrue();
        double[] magenta = loaded.directZoneCoverages().get().get(0).zoneCoverage01();
        assertThat(magenta).hasSize(16);
        for (double v : magenta) {
            assertThat(v).isCloseTo(0.10, within(1e-12));
        }
    }

    @Test
    void uncalibratedCurveIsMonotonicWithCyanMagentaYellow() throws Exception {
        Cip3PpfSeparationSource source = new Cip3PpfSeparationSource();
        LoadedSeparations loaded = source.load(ppf, LoadOptions.defaults());
        List<ChannelZoneCoverage> channels = loaded.directZoneCoverages().orElseThrow();
        ZoneCoverageResult coverage = new ZoneCoverageResult(
                PresetSourceKind.CIP3_PPF,
                16,
                8,
                16,
                true,
                channels,
                loaded.warnings()
        );
        InkKeyResult keys = InkKeyConverter.convert(
                coverage,
                ConverterConfig.uncalibratedLinear(List.of("C", "M", "Y", "K", "PANTONE 485 C"))
        );
        assertThat(keys.calibrated()).isFalse();
        assertThat(keys.warnings().stream().anyMatch(w -> w.contains("NO CALIBRADO"))).isTrue();

        var cyan = keys.channels().stream().filter(c -> c.channelKey().equals("C")).findFirst().orElseThrow();
        var magenta = keys.channels().stream().filter(c -> c.channelKey().equals("M")).findFirst().orElseThrow();
        var yellow = keys.channels().stream().filter(c -> c.channelKey().equals("Y")).findFirst().orElseThrow();

        for (int i = 1; i < 16; i++) {
            assertThat(cyan.zones()[i].openingPercent())
                    .as("Cyan zona %d", i + 1)
                    .isGreaterThan(cyan.zones()[i - 1].openingPercent());
            assertThat(magenta.zones()[i].openingPercent())
                    .as("Magenta zona %d", i + 1)
                    .isLessThan(magenta.zones()[i - 1].openingPercent());
            assertThat(yellow.zones()[i].openingPercent())
                    .isCloseTo(10.0, within(1e-6));
        }
    }
}
