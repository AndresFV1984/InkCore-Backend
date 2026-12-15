package com.inkcore.application.productionorder.usecase;

import java.math.BigDecimal;
import java.util.List;

public record UpdateProductionOrderPostpressCommand(
        Long version,
        Boolean completed,
        List<OperatorAssignmentCommand> operators,
        String operatorUserId,
        String discountType,
        BigDecimal discountValue,
        List<PostpressRecordInput> records,
        List<MachineUsageInput> machineUsages,
        BigDecimal plannedWastePercentage,
        OutsourcedStageCommand outsourcedPricing,
        /** null = no modifica; [] limpia los slots de la fase. */
        List<OutsourcedItemUsageInput> outsourcedItemUsages
) {
    public record PostpressRecordInput(
            String recordId,
            String plateId,
            Boolean completed,
            List<PostpressLineInput> lines
    ) {
    }

    public record PostpressLineInput(
            String lineId,
            String catalogItemId,
            String source,
            BigDecimal valuePerCm2,
            BigDecimal minCost,
            BigDecimal areaFactor,
            Integer goodSizes,
            BigDecimal calculatedPrice,
            BigDecimal chargedPrice,
            Boolean positive,
            Boolean cliche,
            /** CM2 (default) o THOUSAND. */
            String pricingMode,
            /** Primer tramo de la tarifa por millar usada (THOUSAND). */
            String thousandRateId
    ) {
    }
}
