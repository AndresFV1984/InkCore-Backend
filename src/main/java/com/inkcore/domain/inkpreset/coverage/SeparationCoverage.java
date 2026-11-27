package com.inkcore.domain.inkpreset.coverage;

import java.util.Arrays;
import java.util.Objects;

/**
 * Cobertura por zona ya en fracción 0–1 para una separación.
 */
public record SeparationCoverage(
        String channelKey,
        String displayName,
        boolean spot,
        double[] coverage01,
        boolean missingCoverage
) {
    public SeparationCoverage {
        Objects.requireNonNull(channelKey, "channelKey");
        displayName = displayName == null || displayName.isBlank() ? channelKey : displayName.trim();
        coverage01 = coverage01 == null ? new double[0] : Arrays.copyOf(coverage01, coverage01.length);
    }

    public static SeparationCoverage missing(String channelKey, String displayName, boolean spot) {
        return new SeparationCoverage(channelKey, displayName, spot, new double[0], true);
    }

    public static SeparationCoverage of(
            String channelKey,
            String displayName,
            boolean spot,
            double[] coverage01
    ) {
        return new SeparationCoverage(channelKey, displayName, spot, coverage01, false);
    }
}
