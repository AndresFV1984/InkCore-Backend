package com.inkcore.domain.inkpreset.coverage;

import java.awt.image.Raster;

/**
 * TIFF 1-bit: cobertura = proporción de píxeles de tinta por zona (lectura por filas/strips).
 * Escala declarada de la muestra cruda: 0/1 → {@link DeclaredCoverageScale#FRACTION_0_1}.
 * Si ImageIO expone 0/255, se usa {@link DeclaredCoverageScale#UINT8_0_255} (declarada, no heurística).
 */
public final class OneBitTiffCoverageAdapter {

    private OneBitTiffCoverageAdapter() {
    }

    public static DeclaredCoverageScale declaredScale() {
        return DeclaredCoverageScale.FRACTION_0_1;
    }

    public static float sampleToInk01(
            String separation,
            int contextIndex,
            double rawSample,
            boolean inkIsDark
    ) {
        double reflectance;
        if (rawSample <= 1.0 + CoverageNormalization.ROUNDING_TOLERANCE) {
            reflectance = CoverageNormalization.toCoverage01(
                    separation, contextIndex, rawSample, DeclaredCoverageScale.FRACTION_0_1
            );
        } else if (rawSample <= 255.0 + CoverageNormalization.ROUNDING_TOLERANCE) {
            // ImageIO a veces entrega 1-bit como 0/255 — escala 8-bit declarada.
            reflectance = CoverageNormalization.toCoverage01(
                    separation, contextIndex, rawSample, DeclaredCoverageScale.UINT8_0_255
            );
        } else {
            throw new IllegalArgumentException(
                    "Muestra fuera de escala 1-bit/8-bit en '" + separation
                            + "' índice=" + contextIndex + " valor=" + rawSample
            );
        }
        double ink = inkIsDark ? (1.0 - reflectance) : reflectance;
        if (ink < 0.0) {
            return 0f;
        }
        if (ink > 1.0) {
            return 1f;
        }
        return (float) ink;
    }

    /** Cobertura media por zona (franjas verticales), recorriendo el raster por filas. */
    public static double[] zoneMeansFromRaster(
            String separation,
            Raster raster,
            int width,
            int height,
            int zones,
            boolean inkIsDark
    ) {
        if (zones < 1) {
            throw new IllegalArgumentException("zones must be >= 1");
        }
        double[] sums = new double[zones];
        long[] counts = new long[zones];
        int idx = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float ink = sampleToInk01(separation, ++idx, raster.getSampleDouble(x, y, 0), inkIsDark);
                int zone = (int) ((long) x * zones / width);
                if (zone >= zones) {
                    zone = zones - 1;
                }
                sums[zone] += ink;
                counts[zone]++;
            }
        }
        double[] means = new double[zones];
        for (int z = 0; z < zones; z++) {
            means[z] = counts[z] == 0 ? 0 : sums[z] / counts[z];
        }
        return means;
    }
}
