package com.inkcore.domain.inkpreset.coverage;

import java.awt.image.Raster;

/**
 * Adaptador de muestras 8-bit (vista previa / tiffsep): escala declarada 0–255 → /255.
 * {@code inkIsDark=true}: valor bajo = tinta (plancha típica fondo claro).
 */
public final class EightBitRasterCoverageAdapter {

    private EightBitRasterCoverageAdapter() {
    }

    public static DeclaredCoverageScale declaredScale() {
        return DeclaredCoverageScale.UINT8_0_255;
    }

    /**
     * @param rawSample muestra cruda 0–255 (o 0–1 si el raster ya entregó 0/1 en 8-bit)
     * @param inkIsDark polaridad: true → tinta = oscuro
     */
    public static float sampleToCoverage01(
            String separation,
            int contextIndex,
            double rawSample,
            boolean inkIsDark
    ) {
        double reflectance = CoverageNormalization.toCoverage01(
                separation,
                contextIndex,
                rawSample,
                DeclaredCoverageScale.UINT8_0_255
        );
        double ink = inkIsDark ? (1.0 - reflectance) : reflectance;
        if (ink < 0.0) {
            return 0f;
        }
        if (ink > 1.0) {
            return 1f;
        }
        return (float) ink;
    }

    public static float[] rasterToCoverage01(
            String separation,
            Raster raster,
            int width,
            int height,
            boolean inkIsDark
    ) {
        float[] out = new float[width * height];
        int i = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double raw = raster.getSampleDouble(x, y, 0);
                out[i++] = sampleToCoverage01(separation, i, raw, inkIsDark);
            }
        }
        return out;
    }
}
