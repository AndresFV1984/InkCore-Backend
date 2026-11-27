package com.inkcore.domain.inkpreset.calc;

import java.util.Arrays;

/**
 * Agrupa o expande coberturas por zona cuando el RIP entrega N muestras
 * y la máquina tiene M tornillos: promedio ponderado por solape de bins.
 */
public final class ZoneBinResampler {

    private ZoneBinResampler() {
    }

    public static double[] toZoneCount(double[] source, int targetZones) {
        if (targetZones < 1) {
            throw new IllegalArgumentException("targetZones must be >= 1");
        }
        if (source == null || source.length == 0) {
            return new double[targetZones];
        }
        if (source.length == targetZones) {
            return Arrays.copyOf(source, source.length);
        }
        double[] out = new double[targetZones];
        for (int t = 0; t < targetZones; t++) {
            double start = (double) t * source.length / targetZones;
            double end = (double) (t + 1) * source.length / targetZones;
            out[t] = averageRange(source, start, end);
        }
        return out;
    }

    public static double[] reverseInPlaceCopy(double[] source) {
        if (source == null || source.length == 0) {
            return source == null ? new double[0] : new double[0];
        }
        double[] out = Arrays.copyOf(source, source.length);
        for (int i = 0, j = out.length - 1; i < j; i++, j--) {
            double tmp = out[i];
            out[i] = out[j];
            out[j] = tmp;
        }
        return out;
    }

    private static double averageRange(double[] source, double start, double end) {
        if (end <= start) {
            int i = Math.min(source.length - 1, Math.max(0, (int) Math.floor(start)));
            return source[i];
        }
        double sum = 0;
        double weight = 0;
        int i0 = Math.max(0, (int) Math.floor(start));
        int i1 = Math.min(source.length - 1, (int) Math.ceil(end) - 1);
        for (int i = i0; i <= i1; i++) {
            double segStart = Math.max(start, i);
            double segEnd = Math.min(end, i + 1.0);
            double w = segEnd - segStart;
            if (w <= 0) {
                continue;
            }
            sum += source[i] * w;
            weight += w;
        }
        return weight <= 0 ? 0 : sum / weight;
    }
}
