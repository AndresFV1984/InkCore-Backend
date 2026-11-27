package com.inkcore.infrastructure.in.rest.productionorders;

import com.inkcore.application.productionorder.usecase.GetProductionOrderCostSummaryUseCase;
import com.inkcore.domain.productionorder.model.ActualCostLine;
import com.inkcore.domain.productionorder.model.CostBaselineLine;
import com.inkcore.domain.productionorder.model.CostSummary;
import com.inkcore.domain.productionorder.model.WasteRecord;
import com.inkcore.domain.productionorder.service.CostVarianceCalculator;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Schema(
        name = "ProductionOrderCostSummaryResponse",
        description = "Resumen derivado de costos (estimado vs real), baseline congelado, líneas reales y varianza por etapa"
)
public record CostSummaryResponse(
        @Schema(example = "a1b2c3d4-e5f6-7890-abcd-ef1234567890")
        String productionOrderId,
        @Schema(example = "company-seed-001")
        String companyId,
        BigDecimal estimatedMaterialCost,
        BigDecimal estimatedMachineCost,
        BigDecimal estimatedWasteCost,
        @Schema(description = "Suma de planned_cost de las mermas. El desperdicio no entra aquí.")
        BigDecimal estimatedMermaCost,
        BigDecimal estimatedTotalCost,
        @Schema(description = "Si hay actualCostLines: suma quantity×unitCost; si no, igual al estimado.")
        BigDecimal actualMaterialCost,
        BigDecimal actualMachineCost,
        @Schema(description = "Merma real más desperdicio. actual_total_cost lo incluye por esta columna.")
        BigDecimal actualWasteCost,
        @Schema(description = "Suma de la merma real. Si aún no hay cantidad real, usa el planificado.")
        BigDecimal actualMermaCost,
        @Schema(description = "Pérdida del taller por exceso o retrabajo. No modifica quotedPrice.")
        BigDecimal actualDesperdicioCost,
        BigDecimal actualTotalCost,
        @Schema(description = "totalToCharge de la OP (precio cotizado tras descuentos de cobro)", example = "1650000.00")
        BigDecimal quotedPrice,
        @Schema(description = "quotedPrice - estimatedTotalCost")
        BigDecimal estimatedMargin,
        @Schema(description = "quotedPrice - actualTotalCost")
        BigDecimal actualMargin,
        @Schema(description = "Margen real como porcentaje del precio cotizado", example = "-3.39")
        BigDecimal actualMarginPct,
        @Schema(description = "TRUE tras el primer IN_PROGRESS*: estimated_* y quotedPrice quedan fijos")
        boolean estimatesFrozen,
        @Schema(description = "Momento del freeze en production_orders; null si aún no se aprobó a planta")
        LocalDateTime estimatesFrozenAt,
        LocalDateTime updatedAt,
        @Schema(description = "Registros de desperdicio de la orden (exceso y retrabajo)")
        List<DesperdicioResponse> desperdicios,
        @Schema(description = "Snapshot de insumos al freeze; vacío si estimatesFrozen=false")
        List<BaselineLineResponse> baselineLines,
        @Schema(description = "Costos reales capturados post-aprobación; alimentan actualMaterialCost")
        List<ActualCostLineResponse> actualCostLines,
        @Schema(description = "Varianza precio/cantidad y ganancia de etapa (estimado − real)")
        List<PhaseVarianceResponse> stageVariances,
        VarianceTotalsResponse varianceTotals
) {
    public static CostSummaryResponse from(GetProductionOrderCostSummaryUseCase.ProductionOrderCostRead read) {
        CostSummary summary = read.summary();
        CostVarianceCalculator.OrderVariance variance = read.variance();
        return new CostSummaryResponse(
                summary.getProductionOrderId(),
                summary.getCompanyId(),
                summary.getEstimatedMaterialCost(),
                summary.getEstimatedMachineCost(),
                summary.getEstimatedWasteCost(),
                summary.getEstimatedMermaCost(),
                summary.getEstimatedTotalCost(),
                summary.getActualMaterialCost(),
                summary.getActualMachineCost(),
                summary.getActualWasteCost(),
                summary.getActualMermaCost(),
                summary.getActualDesperdicioCost(),
                summary.getActualTotalCost(),
                summary.getQuotedPrice(),
                summary.getEstimatedMargin(),
                summary.getActualMargin(),
                summary.getActualMarginPct(),
                summary.isEstimatesFrozen(),
                read.estimatesFrozenAt(),
                summary.getUpdatedAt(),
                read.desperdicios().stream().map(DesperdicioResponse::from).toList(),
                read.baselineLines().stream().map(BaselineLineResponse::from).toList(),
                read.actualCostLines().stream().map(ActualCostLineResponse::from).toList(),
                variance.phases().stream().map(PhaseVarianceResponse::from).toList(),
                VarianceTotalsResponse.from(variance)
        );
    }

    @Schema(name = "ProductionOrderDesperdicioResponse")
    public record DesperdicioResponse(
            @Schema(allowableValues = {"preprensa", "corte-papel", "impresion", "terminados", "acabados"})
            String phase,
            @Schema(allowableValues = {"exceso", "retrabajo"})
            String wasteOrigin,
            BigDecimal actualQuantity,
            BigDecimal actualCost,
            @Schema(description = "Etiqueta del motivo de la merma")
            String note
    ) {
        static DesperdicioResponse from(WasteRecord record) {
            return new DesperdicioResponse(
                    record.getPhase(),
                    record.getWasteOrigin(),
                    record.getActualQuantity(),
                    record.getActualCost(),
                    record.getNote()
            );
        }
    }

    @Schema(name = "ProductionOrderCostBaselineLineResponse")
    public record BaselineLineResponse(
            @Schema(example = "baseline-line-001")
            String baselineLineId,
            @Schema(allowableValues = {"preprensa", "corte-papel", "impresion", "terminados", "acabados"})
            String phase,
            @Schema(
                    description = "Clasificador del backend (sin enum cerrado en BD). Valores actuales: "
                            + "PAPER, CUT, PLATE, DESIGN, NEW_PLATE, ASSEMBLY, INK, POSTPRESS, MACHINE, WASTE, OTHER.",
                    example = "PAPER"
            )
            String lineKind,
            String sourceRefId,
            String supplyName,
            BigDecimal quantity,
            BigDecimal unitCost,
            BigDecimal totalCost
    ) {
        public static BaselineLineResponse from(CostBaselineLine line) {
            return new BaselineLineResponse(
                    line.getProductionOrderCostBaselineLineId(),
                    line.getPhase(),
                    line.getLineKind(),
                    line.getSourceRefId(),
                    line.getSupplyName(),
                    line.getQuantity(),
                    line.getUnitCost(),
                    line.getTotalCost()
            );
        }
    }

    @Schema(name = "ProductionOrderActualCostLineResponse")
    public record ActualCostLineResponse(
            @Schema(example = "actual-cost-line-001")
            String actualCostLineId,
            @Schema(allowableValues = {"preprensa", "corte-papel", "impresion", "terminados", "acabados"})
            String phase,
            @Schema(description = "Línea de baseline comparada (opcional)", example = "baseline-line-001")
            String baselineLineId,
            String supplyName,
            BigDecimal quantity,
            BigDecimal unitCost,
            @Schema(description = "quantity × unitCost (columna generada)")
            BigDecimal totalCost,
            String supplierId,
            String supplierName,
            LocalDate costDate,
            String notes
    ) {
        public static ActualCostLineResponse from(ActualCostLine line) {
            return new ActualCostLineResponse(
                    line.getProductionOrderActualCostLineId(),
                    line.getPhase(),
                    line.getBaselineLineId(),
                    line.getSupplyName(),
                    line.getQuantity(),
                    line.getUnitCost(),
                    line.getTotalCost(),
                    line.getSupplierId(),
                    line.getSupplierName(),
                    line.getCostDate(),
                    line.getNotes()
            );
        }
    }

    @Schema(name = "ProductionOrderPhaseVarianceResponse")
    public record PhaseVarianceResponse(
            @Schema(allowableValues = {"preprensa", "corte-papel", "impresion", "terminados", "acabados"})
            String phase,
            BigDecimal estimatedTotal,
            BigDecimal actualTotal,
            @Schema(description = "(unitCost real − unitCost baseline) × quantity real")
            BigDecimal priceVariance,
            @Schema(description = "(quantity real − quantity baseline) × unitCost baseline")
            BigDecimal quantityVariance,
            BigDecimal totalVariance,
            @Schema(description = "Ganancia/sobrecosto de la etapa = estimado − real (precio al cliente no cambia)")
            BigDecimal stageGain
    ) {
        static PhaseVarianceResponse from(CostVarianceCalculator.PhaseVariance phase) {
            return new PhaseVarianceResponse(
                    phase.phase(),
                    phase.estimatedTotal(),
                    phase.actualTotal(),
                    phase.priceVariance(),
                    phase.quantityVariance(),
                    phase.totalVariance(),
                    phase.stageGain()
            );
        }
    }

    @Schema(name = "ProductionOrderVarianceTotalsResponse")
    public record VarianceTotalsResponse(
            BigDecimal estimatedTotal,
            BigDecimal actualTotal,
            BigDecimal priceVariance,
            BigDecimal quantityVariance,
            BigDecimal totalVariance,
            BigDecimal stageGain
    ) {
        static VarianceTotalsResponse from(CostVarianceCalculator.OrderVariance variance) {
            return new VarianceTotalsResponse(
                    variance.estimatedTotal(),
                    variance.actualTotal(),
                    variance.priceVariance(),
                    variance.quantityVariance(),
                    variance.totalVariance(),
                    variance.stageGain()
            );
        }
    }
}
