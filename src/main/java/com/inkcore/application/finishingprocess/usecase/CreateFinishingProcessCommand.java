package com.inkcore.application.finishingprocess.usecase;

import java.math.BigDecimal;

public record CreateFinishingProcessCommand(
        String companyId,
        String name,
        BigDecimal minCost,
        BigDecimal valuePerCm2,
        Boolean quickAccess,
        Boolean state,
        /** null = no cambia (al crear: false). */
        Boolean appliesThousandRate
) {
    public CreateFinishingProcessCommand(
            String companyId,
            String name,
            BigDecimal minCost,
            BigDecimal valuePerCm2,
            Boolean quickAccess,
            Boolean state
    ) {
        this(companyId, name, minCost, valuePerCm2, quickAccess, state, null);
    }
}
