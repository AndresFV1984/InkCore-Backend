package com.inkcore.domain.inkpreset.calc;

import com.inkcore.domain.inkpreset.calc.InkKeyConverter.LutPoint;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Fase 4: reajusta curva por tramos con promedio ponderado cobertura→apertura final,
 * manteniendo monotonicidad creciente.
 */
public final class CalibrationCurveLearner {

    private CalibrationCurveLearner() {
    }

    public record Observation(double coverage01, double finalOpeningPercent, double weight) {
        public Observation {
            if (weight <= 0) {
                throw new IllegalArgumentException("weight must be > 0");
            }
        }
    }

    /**
     * @param previous curva anterior (puede ser lineal)
     * @param samples  pares cobertura predicha / apertura final medida en máquina
     */
    public static List<LutPoint> learn(List<LutPoint> previous, List<Observation> samples) {
        List<LutPoint> base = previous == null || previous.isEmpty()
                ? List.of(new LutPoint(0, 0), new LutPoint(1, 100))
                : previous;
        if (samples == null || samples.isEmpty()) {
            return List.copyOf(base);
        }

        // 5 tramos uniformes en cobertura
        int bins = 5;
        double[] sumY = new double[bins];
        double[] sumW = new double[bins];
        for (Observation s : samples) {
            double c = clamp01(s.coverage01());
            int b = Math.min(bins - 1, (int) Math.floor(c * bins));
            if (c >= 1.0) {
                b = bins - 1;
            }
            sumY[b] += s.finalOpeningPercent() * s.weight();
            sumW[b] += s.weight();
        }

        List<LutPoint> next = new ArrayList<>();
        next.add(new LutPoint(0, interpolate(base, 0)));
        for (int b = 0; b < bins; b++) {
            double cov = (b + 0.5) / bins;
            double opening;
            if (sumW[b] > 0) {
                // mezcla 70% muestra / 30% curva previa (suavizado)
                double sample = sumY[b] / sumW[b];
                double prior = interpolate(base, cov);
                opening = 0.7 * sample + 0.3 * prior;
            } else {
                opening = interpolate(base, cov);
            }
            next.add(new LutPoint(cov, clamp(opening, 0, 100)));
        }
        next.add(new LutPoint(1, interpolate(base, 1)));
        return enforceMonotonic(next);
    }

    static List<LutPoint> enforceMonotonic(List<LutPoint> points) {
        List<LutPoint> sorted = points.stream()
                .sorted(Comparator.comparingDouble(LutPoint::coverage01))
                .toList();
        List<LutPoint> out = new ArrayList<>();
        double last = Double.NEGATIVE_INFINITY;
        for (LutPoint p : sorted) {
            double y = Math.max(last, p.openingPercent());
            out.add(new LutPoint(p.coverage01(), clamp(y, 0, 100)));
            last = y;
        }
        return out;
    }

    static double interpolate(List<LutPoint> pts, double coverage01) {
        return InkKeyConverter.lut(
                new InkKeyConverter.ChannelCurve("tmp", pts, 0),
                coverage01
        );
    }

    private static double clamp01(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
