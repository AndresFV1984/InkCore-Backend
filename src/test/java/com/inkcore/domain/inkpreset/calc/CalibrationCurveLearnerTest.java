package com.inkcore.domain.inkpreset.calc;

import com.inkcore.domain.inkpreset.calc.CalibrationCurveLearner.Observation;
import com.inkcore.domain.inkpreset.calc.InkKeyConverter.LutPoint;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CalibrationCurveLearnerTest {

    @Test
    void learn_keepsMonotonicIncreasing() {
        List<LutPoint> prev = List.of(new LutPoint(0, 0), new LutPoint(1, 100));
        List<Observation> samples = List.of(
                new Observation(0.2, 15, 1),
                new Observation(0.5, 40, 1),
                new Observation(0.8, 70, 1)
        );
        List<LutPoint> next = CalibrationCurveLearner.learn(prev, samples);
        double last = -1;
        for (LutPoint p : next) {
            assertThat(p.openingPercent()).isGreaterThanOrEqualTo(last);
            last = p.openingPercent();
        }
    }
}
