package com.inkcore.domain.inkpreset.model;

import java.util.Arrays;

/**
 * Cobertura media por zona [0..1] para un canal.
 */
public record ChannelZoneCoverage(
        String channelKey,
        String displayName,
        boolean spot,
        double[] zoneCoverage01,
        double globalMean01,
        double min01,
        double max01
) {
    public ChannelZoneCoverage {
        zoneCoverage01 = zoneCoverage01 == null ? new double[0] : Arrays.copyOf(zoneCoverage01, zoneCoverage01.length);
    }

    public int zones() {
        return zoneCoverage01.length;
    }
}
