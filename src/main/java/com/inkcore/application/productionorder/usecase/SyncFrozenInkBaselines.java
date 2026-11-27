package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.productionorder.model.CostBaselineLine;
import com.inkcore.domain.productionorder.model.Plate;
import com.inkcore.domain.productionorder.model.PrintConfig;
import com.inkcore.domain.productionorder.model.PrintEntry;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.ports.out.CostBaselineLineRepositoryPort;
import com.inkcore.domain.station.model.StationPhase;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Tras congelar estimados, si en impresión se agregan tintas por plancha,
 * las incorpora al baseline sin reescribir las líneas ya existentes.
 */
@Component
public class SyncFrozenInkBaselines {

    private final CostBaselineLineRepositoryPort baselineRepository;
    private final ProductionOrderSupport support;

    public SyncFrozenInkBaselines(
            CostBaselineLineRepositoryPort baselineRepository,
            ProductionOrderSupport support
    ) {
        this.baselineRepository = baselineRepository;
        this.support = support;
    }

    public List<CostBaselineLine> ensureMissingInks(
            ProductionOrder order,
            List<CostBaselineLine> currentBaseline
    ) {
        if (order == null || !order.isEstimatesFrozen() || order.getPrints() == null || order.getPrints().isEmpty()) {
            return currentBaseline == null ? List.of() : currentBaseline;
        }

        Set<String> existingInkRefs = new HashSet<>();
        if (currentBaseline != null) {
            for (CostBaselineLine line : currentBaseline) {
                if ("INK".equals(line.getLineKind()) && line.getSourceRefId() != null && !line.getSourceRefId().isBlank()) {
                    existingInkRefs.add(line.getSourceRefId());
                }
            }
        }

        LocalDateTime frozenAt = order.getEstimatesFrozenAt() != null ? order.getEstimatesFrozenAt() : support.now();
        List<CostBaselineLine> missing = new ArrayList<>();
        for (PrintConfig print : order.getPrints()) {
            BigDecimal inkTotal = printInkTotal(print);
            if (inkTotal.signum() <= 0) {
                continue;
            }
            String sourceRef = print.getPlateId() != null && !print.getPlateId().isBlank()
                    ? print.getPlateId()
                    : print.getPrintId();
            if (sourceRef == null || sourceRef.isBlank() || existingInkRefs.contains(sourceRef)) {
                continue;
            }
            missing.add(CostBaselineLine.of(
                    order.getCompanyId(),
                    order.getProductionOrderId(),
                    StationPhase.IMPRESION.getApiValue(),
                    "INK",
                    sourceRef,
                    inkSupplyName(order, print),
                    BigDecimal.ONE,
                    inkTotal,
                    frozenAt
            ));
        }

        if (missing.isEmpty()) {
            return currentBaseline == null ? List.of() : currentBaseline;
        }

        baselineRepository.appendAll(missing);
        List<CostBaselineLine> merged = new ArrayList<>(currentBaseline == null ? List.of() : currentBaseline);
        merged.addAll(missing);
        return merged;
    }

    private static BigDecimal printInkTotal(PrintConfig print) {
        BigDecimal amount = BigDecimal.ZERO;
        if (print.getEntries() != null) {
            for (PrintEntry entry : print.getEntries()) {
                amount = amount.add(money(entry.getBasicPrintingPrice()));
                amount = amount.add(money(entry.getPantonePrintingPrice()));
                amount = amount.add(money(entry.getPantoneInkChargePrice()));
            }
        }
        return amount.add(money(print.getSherpaTestPrice()));
    }

    private static String inkSupplyName(ProductionOrder order, PrintConfig print) {
        String plateName = null;
        if (print.getPlateId() != null && order.getPlates() != null) {
            for (Plate plate : order.getPlates()) {
                if (print.getPlateId().equals(plate.getPlateId())) {
                    plateName = plate.getPlateName();
                    break;
                }
            }
        }
        if (plateName != null && !plateName.isBlank()) {
            return "Tintas · " + plateName.trim();
        }
        return "Tintas";
    }

    private static BigDecimal money(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
