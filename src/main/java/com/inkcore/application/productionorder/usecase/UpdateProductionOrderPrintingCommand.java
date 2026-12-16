package com.inkcore.application.productionorder.usecase;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record UpdateProductionOrderPrintingCommand(
        Long version,
        Boolean completed,
        List<OperatorAssignmentCommand> operators,
        String operatorUserId,
        BigDecimal plannedOperationalWastePercentage,
        List<MachineUsageInput> machineUsages,
        List<PrintInput> prints,
        BigDecimal plannedMakereadyQuantity,
        OutsourcedStageCommand outsourcedPricing,
        List<OutsourcedItemUsageInput> outsourcedItemUsages
) {
    public record PrintInput(
            String printId,
            String plateId,
            Boolean clientSuppliesSherpa,
            BigDecimal sherpaTestPrice,
            BigDecimal machineOutputValue,
            Map<String, Object> inkEstimation,
            String printingDiscountType,
            BigDecimal printingDiscountValue,
            Boolean completed,
            List<PrintEntryInput> entries
    ) {
    }

    public record PrintEntryInput(
            String printEntryId,
            Integer shotsInkCount,
            List<String> shotsInks,
            Integer reverseInkCount,
            List<String> reverseInks,
            String basicFlipType,
            String basicThousandRateId,
            BigDecimal basicRatePrice,
            BigDecimal basicRateGripperFlipPrice,
            BigDecimal basicRateSquareFlipPrice,
            BigDecimal basicCalculatedThousands,
            BigDecimal basicPrintingPrice,
            String pantoneFlipType,
            Boolean clientSuppliesPantoneInk,
            BigDecimal pantoneInkChargePrice,
            String pantoneThousandRateId,
            BigDecimal pantoneRatePrice,
            BigDecimal pantoneRateGripperFlipPrice,
            BigDecimal pantoneRateSquareFlipPrice,
            BigDecimal pantoneCalculatedThousands,
            BigDecimal pantonePrintingPrice,
            String printingThousandRateId,
            String pantonePrintingThousandRateId,
            List<Integer> shotsDisabledSlots,
            List<Integer> reverseDisabledSlots
    ) {
    }
}
