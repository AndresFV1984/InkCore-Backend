package com.inkcore.application.productionorder.usecase;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateProductionOrderCommand(
        String clientId,
        String workName,
        String sellerId,
        LocalDate orderDate,
        Integer requestedQuantity,
        Integer proposalQuantity1,
        Integer proposalQuantity2,
        String operatorUserId,
        /** Ancho final de la pieza (mm), sin sangrado. Obligatorio al crear. */
        BigDecimal finalWidthMm,
        /** Alto final de la pieza (mm), sin sangrado. Obligatorio al crear. */
        BigDecimal finalHeightMm
) {
    /** Compatibilidad: sin medida final (la valida el caso de uso). */
    public CreateProductionOrderCommand(
            String clientId,
            String workName,
            String sellerId,
            LocalDate orderDate,
            Integer requestedQuantity,
            Integer proposalQuantity1,
            Integer proposalQuantity2,
            String operatorUserId
    ) {
        this(clientId, workName, sellerId, orderDate, requestedQuantity, proposalQuantity1, proposalQuantity2,
                operatorUserId, null, null);
    }
}
