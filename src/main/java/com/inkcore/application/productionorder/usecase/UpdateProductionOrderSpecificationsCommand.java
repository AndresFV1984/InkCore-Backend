package com.inkcore.application.productionorder.usecase;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record UpdateProductionOrderSpecificationsCommand(
        Long version,
        String clientId,
        String workName,
        String sellerId,
        LocalDate orderDate,
        Integer requestedQuantity,
        Integer proposalQuantity1,
        Integer proposalQuantity2,
        List<OperatorAssignmentCommand> operators,
        String operatorUserId,
        /** Ancho final de la pieza (mm). Una vez definido solo se puede cambiar. */
        BigDecimal finalWidthMm,
        /** Alto final de la pieza (mm). Una vez definido solo se puede cambiar. */
        BigDecimal finalHeightMm
) {
    /** Compatibilidad: sin medida final (órdenes antiguas). */
    public UpdateProductionOrderSpecificationsCommand(
            Long version,
            String clientId,
            String workName,
            String sellerId,
            LocalDate orderDate,
            Integer requestedQuantity,
            Integer proposalQuantity1,
            Integer proposalQuantity2,
            List<OperatorAssignmentCommand> operators,
            String operatorUserId
    ) {
        this(version, clientId, workName, sellerId, orderDate, requestedQuantity, proposalQuantity1,
                proposalQuantity2, operators, operatorUserId, null, null);
    }
}
