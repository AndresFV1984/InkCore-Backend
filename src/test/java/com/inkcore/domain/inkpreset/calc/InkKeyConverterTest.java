package com.inkcore.domain.inkpreset.calc;

import com.inkcore.domain.inkpreset.calc.InkKeyConverter.ChannelCurve;
import com.inkcore.domain.inkpreset.calc.InkKeyConverter.ConverterConfig;
import com.inkcore.domain.inkpreset.calc.InkKeyConverter.InkKeyResult;
import com.inkcore.domain.inkpreset.calc.InkKeyConverter.LutPoint;
import com.inkcore.domain.inkpreset.model.ChannelZoneCoverage;
import com.inkcore.domain.inkpreset.model.PresetSourceKind;
import com.inkcore.domain.inkpreset.model.ZoneCoverageResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class InkKeyConverterTest {

    @Test
    void uncalibratedLinear_mapsCoverageToPercentAndPanel() {
        ZoneCoverageResult coverage = new ZoneCoverageResult(
                PresetSourceKind.ONE_BIT_TIFF,
                160,
                40,
                16,
                true,
                List.of(new ChannelZoneCoverage(
                        "K",
                        "Black",
                        false,
                        new double[]{0, 0.5, 1.0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
                        0.09375,
                        0,
                        1
                )),
                List.of()
        );
        InkKeyResult keys = InkKeyConverter.convert(
                coverage,
                ConverterConfig.uncalibratedLinear(List.of("K"))
        );
        assertThat(keys.calibrated()).isFalse();
        assertThat(keys.warnings().stream().anyMatch(w -> w.contains("NO CALIBRADO"))).isTrue();
        assertThat(keys.channels().get(0).zones()[0].emptyZone()).isTrue();
        assertThat(keys.channels().get(0).zones()[0].openingPercent()).isZero();
        assertThat(keys.channels().get(0).zones()[1].openingPercent()).isCloseTo(50, within(0.01));
        assertThat(keys.channels().get(0).zones()[1].panelBars())
                .isCloseTo(2 + 0.5 * (16 - 2), within(0.01));
        assertThat(keys.channels().get(0).zones()[2].openingPercent()).isCloseTo(100, within(0.01));
        assertThat(keys.channels().get(0).zones()[2].highCoverage()).isTrue();
    }

    @Test
    void piecewiseLut_interpolatesBetweenPoints() {
        ChannelCurve curve = new ChannelCurve(
                "C",
                List.of(
                        new LutPoint(0, 0),
                        new LutPoint(0.5, 30),
                        new LutPoint(1, 90)
                ),
                5
        );
        ConverterConfig config = new ConverterConfig(List.of(curve), 2, 16, 0.9, true);
        ZoneCoverageResult coverage = new ZoneCoverageResult(
                PresetSourceKind.JDF_CIP4,
                10,
                10,
                1,
                true,
                List.of(new ChannelZoneCoverage("C", "Cyan", false, new double[]{0.5}, 0.5, 0.5, 0.5)),
                List.of()
        );
        InkKeyResult keys = InkKeyConverter.convert(coverage, config);
        // LUT(0.5)=30 + base 5 = 35
        assertThat(keys.channels().get(0).zones()[0].openingPercent()).isCloseTo(35, within(0.01));
        assertThat(keys.calibrated()).isTrue();
    }
}
