package com.inkcore.domain.inkpreset.coverage;

/**
 * Escala de entrada declarada por cada adaptador de cobertura.
 * La unidad interna del dominio es siempre fracción 0.0–1.0.
 * <p>
 * Prohibido inferir la escala por el valor máximo de la lista o por heurísticas.
 */
public enum DeclaredCoverageScale {

    /** Porcentaje 0–100 (p. ej. adaptador sintético {@code /HDMZoneCoverageValue}). */
    PERCENT_0_100(100.0),

    /** Muestra 8-bit 0–255 (vista previa PPF/imagen, salida típica tiffsep). */
    UINT8_0_255(255.0),

    /**
     * Ya es fracción de tinta 0–1 (p. ej. proporción de píxeles encendidos en TIFF 1-bit
     * tras aplicar polaridad).
     */
    FRACTION_0_1(1.0);

    private final double fullScale;

    DeclaredCoverageScale(double fullScale) {
        this.fullScale = fullScale;
    }

    /** Divisor declarado: {@code cobertura01 = raw / fullScale()}. */
    public double fullScale() {
        return fullScale;
    }
}
