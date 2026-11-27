package com.inkcore.domain.inkpreset.coverage;

import java.util.List;

/**
 * Resultado de un {@link CoverageSource}: coberturas 0–1 por separación/zona.
 *
 * @param zone1OnSheetLeft {@code true} si {@code /CIP3AdmSheetLay /Left} (o ausente);
 *                         {@code false} si {@code /Right} (invertir antes de mapear a máquina).
 */
public record CoverageSheet(
        List<SeparationCoverage> separations,
        List<String> warnings,
        DeclaredCoverageScale scaleUsed,
        boolean zone1OnSheetLeft
) {
    public CoverageSheet {
        separations = separations == null ? List.of() : List.copyOf(separations);
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
        if (scaleUsed == null) {
            scaleUsed = DeclaredCoverageScale.PERCENT_0_100;
        }
    }

    /** Compatibilidad: zona 1 a la izquierda, escala % por defecto. */
    public CoverageSheet(List<SeparationCoverage> separations, List<String> warnings) {
        this(separations, warnings, DeclaredCoverageScale.PERCENT_0_100, true);
    }
}
