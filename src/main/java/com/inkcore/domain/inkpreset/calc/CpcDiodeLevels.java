package com.inkcore.domain.inkpreset.calc;

/**
 * Regla única de diodos del tablero CPC (p. ej. GTO VP 52 = 13 diodos gruesos).
 * {@code 50 %} → {@code 0.5 * diodeCount} puede ser .5; se usa {@link Math#round(double)}
 * en backend y la misma regla en la UI/PDF.
 */
public final class CpcDiodeLevels {

    public static final int GTO_VP52_COARSE_DIODES = 13;

    private CpcDiodeLevels() {
    }

    /**
     * @param openingPercent apertura 0–100
     * @param diodeCount     diodos del tablero (≥ 1)
     * @return diodos encendidos [0..diodeCount]; si hay tinta (&gt;0) al menos 1
     */
    public static int litDiodes(double openingPercent, int diodeCount) {
        if (diodeCount < 1) {
            throw new IllegalArgumentException("diodeCount must be >= 1");
        }
        double pct = Math.max(0, Math.min(100, openingPercent));
        if (pct <= 0) {
            return 0;
        }
        int lit = (int) Math.round((pct / 100.0) * diodeCount);
        return Math.min(diodeCount, Math.max(1, lit));
    }
}
