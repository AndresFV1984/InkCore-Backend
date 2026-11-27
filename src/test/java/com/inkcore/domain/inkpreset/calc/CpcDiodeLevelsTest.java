package com.inkcore.domain.inkpreset.calc;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CpcDiodeLevelsTest {

    @Test
    void fiftyPercentUsesMathRoundOnHalfDiode() {
        // 50% × 13 = 6.5 → Math.round → 7 (misma regla que la UI)
        assertThat(CpcDiodeLevels.litDiodes(50, 13)).isEqualTo(7);
        assertThat(CpcDiodeLevels.litDiodes(0, 13)).isZero();
        assertThat(CpcDiodeLevels.litDiodes(100, 13)).isEqualTo(13);
        // 40% × 13 = 5.2 → round → 5 (ceil habría dado 6)
        assertThat(CpcDiodeLevels.litDiodes(40, 13)).isEqualTo(5);
    }
}
