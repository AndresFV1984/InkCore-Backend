package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.productionorder.model.CostBaselineLine;
import com.inkcore.domain.productionorder.model.Plate;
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
 * Tras congelar estimados, si en preprensa se agregan planchas nuevas,
 * las incorpora al baseline sin reescribir las líneas ya existentes.
 */
@Component
public class SyncFrozenPlateBaselines {

    private final CostBaselineLineRepositoryPort baselineRepository;
    private final ProductionOrderSupport support;

    public SyncFrozenPlateBaselines(
            CostBaselineLineRepositoryPort baselineRepository,
            ProductionOrderSupport support
    ) {
        this.baselineRepository = baselineRepository;
        this.support = support;
    }

    public List<CostBaselineLine> ensureMissingPlates(
            ProductionOrder order,
            List<CostBaselineLine> currentBaseline
    ) {
        if (order == null || !order.isEstimatesFrozen() || order.getPlates() == null || order.getPlates().isEmpty()) {
            return currentBaseline == null ? List.of() : currentBaseline;
        }

        Set<String> existingPlateRefs = new HashSet<>();
        if (currentBaseline != null) {
            for (CostBaselineLine line : currentBaseline) {
                if ("PLATE".equals(line.getLineKind()) && line.getSourceRefId() != null && !line.getSourceRefId().isBlank()) {
                    existingPlateRefs.add(line.getSourceRefId());
                }
            }
        }

        LocalDateTime frozenAt = order.getEstimatesFrozenAt() != null ? order.getEstimatesFrozenAt() : support.now();
        List<CostBaselineLine> missing = new ArrayList<>();
        for (Plate plate : order.getPlates()) {
            String plateId = plate.getPlateId();
            if (plateId == null || plateId.isBlank() || existingPlateRefs.contains(plateId)) {
                continue;
            }
            int count = plate.getPlatesCount() == null ? 0 : plate.getPlatesCount();
            if (count <= 0) {
                continue;
            }
            missing.add(CostBaselineLine.of(
                    order.getCompanyId(),
                    order.getProductionOrderId(),
                    StationPhase.PREPRENSA.getApiValue(),
                    "PLATE",
                    plateId,
                    plate.getPlateName() == null || plate.getPlateName().isBlank() ? "Plancha" : plate.getPlateName(),
                    BigDecimal.valueOf(count),
                    money(plate.getPlatePrice()),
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

    private static BigDecimal money(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
