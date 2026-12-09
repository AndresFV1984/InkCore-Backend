package com.inkcore.application.productionorder.usecase;

import java.math.BigDecimal;
import java.util.List;

public record UpdateProductionOrderPaperCuttingCommand(
        Long version,
        Boolean clientSuppliesPaperDefault,
        Integer roundingMargin,
        Boolean completed,
        List<OperatorAssignmentCommand> operators,
        String operatorUserId,
        String discountType,
        BigDecimal discountValue,
        List<PaperRowInput> paperRows,
        List<MachineUsageInput> machineUsages,
        BigDecimal plannedMakereadyQuantity,
        OutsourcedStageCommand outsourcedPricing,
        List<OutsourcedItemUsageInput> outsourcedItemUsages
) {
    /**
     * @param paperCutLayoutId  si viene, resuelve cutLayoutId desde paper_cut_layouts
     * @param priceRule         PREFERRED | REPLACEMENT | BEST_COST (opcional)
     */
    public record PaperRowInput(
            String paperRowId,
            String plateId,
            String parentRowId,
            String cutRowKey,
            Boolean isMissingSupply,
            Integer missingSheetsQuantity,
            Boolean clientSuppliesPaper,
            String paperId,
            String supplierId,
            String cutLayoutId,
            String paperCutLayoutId,
            String priceRule,
            Boolean isPaperCut,
            Integer deliveredSheetsByClient,
            Integer manualGoodSizes,
            Integer manualSurplus,
            BigDecimal plannedWastePercentage,
            /** Remanente usado como origen del corte (descuenta quantity_available). */
            String paperRemnantId,
            /** MANUAL (null/vacío) o AUTO; ver {@link com.inkcore.domain.productionorder.model.PaperRowLayoutMode}. */
            String layoutMode,
            /** Tarifa de corte elegida a mano (un tramo de su grupo); null = la automática. */
            String selectedCutRateId
    ) {
        /** Compatibilidad: sin tarifa elegida (automática). */
        public PaperRowInput(
                String paperRowId,
                String plateId,
                String parentRowId,
                String cutRowKey,
                Boolean isMissingSupply,
                Integer missingSheetsQuantity,
                Boolean clientSuppliesPaper,
                String paperId,
                String supplierId,
                String cutLayoutId,
                String paperCutLayoutId,
                String priceRule,
                Boolean isPaperCut,
                Integer deliveredSheetsByClient,
                Integer manualGoodSizes,
                Integer manualSurplus,
                BigDecimal plannedWastePercentage,
                String paperRemnantId,
                String layoutMode
        ) {
            this(paperRowId, plateId, parentRowId, cutRowKey, isMissingSupply, missingSheetsQuantity,
                    clientSuppliesPaper, paperId, supplierId, cutLayoutId, paperCutLayoutId, priceRule,
                    isPaperCut, deliveredSheetsByClient, manualGoodSizes, manualSurplus,
                    plannedWastePercentage, paperRemnantId, layoutMode, null);
        }

        /** Compatibilidad con llamadas existentes sin layoutMode (MANUAL). */
        public PaperRowInput(
                String paperRowId,
                String plateId,
                String parentRowId,
                String cutRowKey,
                Boolean isMissingSupply,
                Integer missingSheetsQuantity,
                Boolean clientSuppliesPaper,
                String paperId,
                String supplierId,
                String cutLayoutId,
                String paperCutLayoutId,
                String priceRule,
                Boolean isPaperCut,
                Integer deliveredSheetsByClient,
                Integer manualGoodSizes,
                Integer manualSurplus,
                BigDecimal plannedWastePercentage,
                String paperRemnantId
        ) {
            this(paperRowId, plateId, parentRowId, cutRowKey, isMissingSupply, missingSheetsQuantity,
                    clientSuppliesPaper, paperId, supplierId, cutLayoutId, paperCutLayoutId, priceRule,
                    isPaperCut, deliveredSheetsByClient, manualGoodSizes, manualSurplus,
                    plannedWastePercentage, paperRemnantId, null, null);
        }
    }
}
