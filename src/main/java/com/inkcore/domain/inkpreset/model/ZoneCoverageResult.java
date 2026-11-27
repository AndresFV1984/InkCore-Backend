package com.inkcore.domain.inkpreset.model;

import java.util.List;

/**
 * Resultado del cálculo de cobertura por zona (sin aperturas aún).
 */
public record ZoneCoverageResult(
        PresetSourceKind sourceKind,
        int imageWidthPx,
        int imageHeightPx,
        int zones,
        boolean zone1OnOperatorLeft,
        List<ChannelZoneCoverage> channels,
        List<String> warnings
) {
    public ZoneCoverageResult {
        channels = channels == null ? List.of() : List.copyOf(channels);
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }
}
