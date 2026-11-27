package com.inkcore.domain.inkpreset.calc;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class ZoneBinResamplerTest {

    @Test
    void sameCountReturnsCopy() {
        double[] src = {0.1, 0.2, 0.3};
        double[] out = ZoneBinResampler.toZoneCount(src, 3);
        assertThat(out).containsExactly(0.1, 0.2, 0.3);
        assertThat(out).isNotSameAs(src);
    }

    @Test
    void averagesWhenDownsampling() {
        // 4 muestras → 2 zonas: [0,1]→z0, [2,3]→z1
        double[] src = {0.0, 1.0, 0.5, 0.5};
        double[] out = ZoneBinResampler.toZoneCount(src, 2);
        assertThat(out[0]).isCloseTo(0.5, within(1e-12));
        assertThat(out[1]).isCloseTo(0.5, within(1e-12));
    }

    @Test
    void reverseFlipsOrder() {
        assertThat(ZoneBinResampler.reverseInPlaceCopy(new double[]{1, 2, 3}))
                .containsExactly(3, 2, 1);
    }
}
