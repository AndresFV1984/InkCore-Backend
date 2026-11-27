package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.productionorder.model.ActualCostLine;
import com.inkcore.domain.productionorder.model.CostBaselineLine;
import com.inkcore.domain.productionorder.model.CostSummary;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.model.WasteRecord;
import com.inkcore.domain.productionorder.ports.out.ActualCostLineRepositoryPort;
import com.inkcore.domain.productionorder.ports.out.CostBaselineLineRepositoryPort;
import com.inkcore.domain.productionorder.ports.out.CostSummaryRepositoryPort;
import com.inkcore.domain.productionorder.ports.out.WasteRecordRepositoryPort;
import com.inkcore.domain.productionorder.service.CostVarianceCalculator;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class GetProductionOrderCostSummaryUseCase {

    private final ProductionOrderSupport support;
    private final ProductionOrderCostingCoordinator costing;
    private final CostSummaryRepositoryPort costSummaryRepository;
    private final WasteRecordRepositoryPort wasteRecordRepository;
    private final CostBaselineLineRepositoryPort baselineLineRepository;
    private final ActualCostLineRepositoryPort actualCostLineRepository;
    private final SyncFrozenPlateBaselines syncFrozenPlateBaselines;
    private final SyncFrozenInkBaselines syncFrozenInkBaselines;
    private final SyncFrozenPaperBaselines syncFrozenPaperBaselines;
    private final SyncFrozenPostpressBaselines syncFrozenPostpressBaselines;

    public GetProductionOrderCostSummaryUseCase(
            ProductionOrderSupport support,
            ProductionOrderCostingCoordinator costing,
            CostSummaryRepositoryPort costSummaryRepository,
            WasteRecordRepositoryPort wasteRecordRepository,
            CostBaselineLineRepositoryPort baselineLineRepository,
            ActualCostLineRepositoryPort actualCostLineRepository,
            SyncFrozenPlateBaselines syncFrozenPlateBaselines,
            SyncFrozenInkBaselines syncFrozenInkBaselines,
            SyncFrozenPaperBaselines syncFrozenPaperBaselines,
            SyncFrozenPostpressBaselines syncFrozenPostpressBaselines
    ) {
        this.support = support;
        this.costing = costing;
        this.costSummaryRepository = costSummaryRepository;
        this.wasteRecordRepository = wasteRecordRepository;
        this.baselineLineRepository = baselineLineRepository;
        this.actualCostLineRepository = actualCostLineRepository;
        this.syncFrozenPlateBaselines = syncFrozenPlateBaselines;
        this.syncFrozenInkBaselines = syncFrozenInkBaselines;
        this.syncFrozenPaperBaselines = syncFrozenPaperBaselines;
        this.syncFrozenPostpressBaselines = syncFrozenPostpressBaselines;
    }

    @Transactional
    public ProductionOrderCostRead execute(String productionOrderId, Authentication authentication) {
        String companyId = support.companyId(authentication);
        ProductionOrder order = support.requireOrder(productionOrderId, companyId);
        if (!order.isEstimatesFrozen()) {
            costing.syncQuotedPrice(order);
        }
        CostSummary summary = costSummaryRepository.findByProductionOrderId(companyId, productionOrderId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "COST_SUMMARY_NOT_FOUND",
                        "La orden aún no tiene resumen de costos"
                ));
        List<WasteRecord> desperdicios = wasteRecordRepository.findByProductionOrderId(companyId, productionOrderId)
                .stream()
                .filter(record -> "desperdicio".equals(record.getWasteCategory()))
                .toList();
        List<CostBaselineLine> baseline = baselineLineRepository.findByProductionOrderId(companyId, productionOrderId);
        baseline = syncFrozenPlateBaselines.ensureMissingPlates(order, baseline);
        baseline = syncFrozenPaperBaselines.ensureMissingPaper(order, baseline);
        baseline = syncFrozenInkBaselines.ensureMissingInks(order, baseline);
        baseline = syncFrozenPostpressBaselines.ensureMissingPostpress(order, baseline);
        List<ActualCostLine> actuals = actualCostLineRepository.findByProductionOrderId(companyId, productionOrderId);
        CostVarianceCalculator.OrderVariance variance = CostVarianceCalculator.compare(baseline, actuals);
        return new ProductionOrderCostRead(
                summary,
                desperdicios,
                order.getEstimatesFrozenAt(),
                baseline,
                actuals,
                variance
        );
    }

    public record ProductionOrderCostRead(
            CostSummary summary,
            List<WasteRecord> desperdicios,
            LocalDateTime estimatesFrozenAt,
            List<CostBaselineLine> baselineLines,
            List<ActualCostLine> actualCostLines,
            CostVarianceCalculator.OrderVariance variance
    ) {
    }
}
