package com.inkcore.domain.inkpreset.coverage;

/**
 * Conversión única raw → cobertura 0–1 según escala declarada del adaptador.
 * Valida el rango; no recorta en silencio valores fuera de tolerancia.
 */
public final class CoverageNormalization {

    public static final double ROUNDING_TOLERANCE = 0.001;

    private CoverageNormalization() {
    }

    /**
     * @param separation etiqueta para el mensaje de error
     * @param zoneOneBased zona 1-based (o píxel/índice de contexto)
     * @param raw valor en la escala declarada del adaptador
     * @param scale escala de entrada (nunca inferida)
     */
    public static double toCoverage01(
            String separation,
            int zoneOneBased,
            double raw,
            DeclaredCoverageScale scale
    ) {
        if (scale == null) {
            throw new IllegalArgumentException("declared scale required");
        }
        double coverage01 = raw / scale.fullScale();
        if (coverage01 < -ROUNDING_TOLERANCE || coverage01 > 1.0 + ROUNDING_TOLERANCE) {
            throw new IllegalArgumentException(
                    "Cobertura fuera de rango [0,1] tras normalizar (escala "
                            + scale.name() + " / " + scale.fullScale() + "): "
                            + "separación='" + separation + "', zona=" + zoneOneBased
                            + ", valorLeido=" + raw
                            + ", cobertura01=" + coverage01
            );
        }
        if (coverage01 < 0) {
            return 0.0;
        }
        if (coverage01 > 1) {
            return 1.0;
        }
        return coverage01;
    }
}
