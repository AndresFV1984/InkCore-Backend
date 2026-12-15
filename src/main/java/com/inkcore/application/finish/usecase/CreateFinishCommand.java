package com.inkcore.application.finish.usecase;

import java.math.BigDecimal;

public record CreateFinishCommand(
        String companyId,
        String name,
        BigDecimal minCost,
        BigDecimal valuePerCm2,
        Boolean quickAccess,
        Boolean state,
        /** null = no cambia (al crear: false). */
        Boolean appliesThousandRate
) {
    public CreateFinishCommand(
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
