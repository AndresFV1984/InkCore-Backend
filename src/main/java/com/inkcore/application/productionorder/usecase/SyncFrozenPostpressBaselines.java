package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.productionorder.model.CostBaselineLine;
import com.inkcore.domain.productionorder.model.PostpressLine;
import com.inkcore.domain.productionorder.model.PostpressRecord;
import com.inkcore.domain.productionorder.model.PostpressType;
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
 * Tras congelar estimados, si en terminados/acabados se agregan líneas de postprensa,
 * las incorpora al baseline sin reescribir las ya existentes.
 */
@Component
public class SyncFrozenPostpressBaselines {

    private final CostBaselineLineRepositoryPort baselineRepository;
    private final ProductionOrderSupport support;

    public SyncFrozenPostpressBaselines(
            CostBaselineLineRepositoryPort baselineRepository,
            ProductionOrderSupport support
    ) {
        this.baselineRepository = baselineRepository;
        this.support = support;
    }

    public List<CostBaselineLine> ensureMissingPostpress(
            ProductionOrder order,
            List<CostBaselineLine> currentBaseline
    ) {
        if (order == null || !order.isEstimatesFrozen()
                || order.getPostpressRecords() == null || order.getPostpressRecords().isEmpty()) {
            return currentBaseline == null ? List.of() : currentBaseline;
        }

        Set<String> existingRefs = new HashSet<>();
        if (currentBaseline != null) {
            for (CostBaselineLine line : currentBaseline) {
                if (!"POSTPRESS".equals(line.getLineKind())) {
                    continue;
                }
                String ref = line.getSourceRefId();
                if (ref != null && !ref.isBlank()) {
                    existingRefs.add(ref);
                }
            }
        }

        LocalDateTime frozenAt = order.getEstimatesFrozenAt() != null
                ? order.getEstimatesFrozenAt()
                : support.now();
        List<CostBaselineLine> missing = new ArrayList<>();

        for (PostpressRecord record : order.getPostpressRecords()) {
            if (record.getLines() == null || record.getLines().isEmpty()) {
                continue;
            }
            String phase = record.getType() == PostpressType.FINISHED_PRODUCT
                    ? StationPhase.TERMINADOS.getApiValue()
                    : StationPhase.ACABADOS.getApiValue();

            for (PostpressLine line : record.getLines()) {
                BigDecimal charged = money(line.getChargedPrice());
                if (charged.signum() <= 0) {
                    continue;
                }
                String lineId = line.getLineId();
                if (lineId == null || lineId.isBlank() || existingRefs.contains(lineId)) {
                    continue;
                }
                int pieces = line.getGoodSizes() == null ? 0 : line.getGoodSizes();
                BigDecimal qty = pieces > 0 ? BigDecimal.valueOf(pieces) : BigDecimal.ONE;
                BigDecimal unit = pieces > 0
                        ? charged.divide(qty, 4, RoundingMode.HALF_UP)
                        : charged;
                String name = line.getItemName() == null || line.getItemName().isBlank()
                        ? "Postprensa"
                        : line.getItemName().trim();
                missing.add(CostBaselineLine.of(
                        order.getCompanyId(),
                        order.getProductionOrderId(),
                        phase,
                        "POSTPRESS",
                        lineId,
                        name,
                        qty,
                        unit,
                        frozenAt
                ));
                existingRefs.add(lineId);
            }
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
