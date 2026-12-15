package com.inkcore.application.finishingprocess.usecase;

import java.math.BigDecimal;

public record UpdateFinishingProcessCommand(
        String finishingProcessId,
        String name,
        BigDecimal minCost,
        BigDecimal valuePerCm2,
        boolean quickAccess,
        boolean state,
        /** null = no cambia (al crear: false). */
        Boolean appliesThousandRate
) {
    public UpdateFinishingProcessCommand(
            String finishingProcessId,
            String name,
            BigDecimal minCost,
            BigDecimal valuePerCm2,
            boolean quickAccess,
            boolean state
    ) {
        this(finishingProcessId, name, minCost, valuePerCm2, quickAccess, state, null);
    }
}
