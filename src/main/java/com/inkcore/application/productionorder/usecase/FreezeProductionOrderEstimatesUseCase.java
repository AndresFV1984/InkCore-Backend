package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.productionorder.model.CostBaselineLine;
import com.inkcore.domain.productionorder.model.MachineUsage;
import com.inkcore.domain.productionorder.model.PaperRow;
import com.inkcore.domain.productionorder.model.Plate;
import com.inkcore.domain.productionorder.model.PostpressLine;
import com.inkcore.domain.productionorder.model.PostpressRecord;
import com.inkcore.domain.productionorder.model.PostpressType;
import com.inkcore.domain.productionorder.model.PrintConfig;
import com.inkcore.domain.productionorder.model.PrintEntry;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.model.WasteRecord;
import com.inkcore.domain.productionorder.ports.out.CostBaselineLineRepositoryPort;
import com.inkcore.domain.productionorder.ports.out.CostSummaryRepositoryPort;
import com.inkcore.domain.station.model.StationPhase;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Congela precio cotizado + snapshot de costos estimados en el primer paso a planta.
 */
@Service
public class FreezeProductionOrderEstimatesUseCase {

    private final ProductionOrderCostingCoordinator costing;
    private final CostBaselineLineRepositoryPort baselineRepository;
    private final CostSummaryRepositoryPort costSummaryRepository;
    private final ProductionOrderSupport support;

    public FreezeProductionOrderEstimatesUseCase(
            ProductionOrderCostingCoordinator costing,
            CostBaselineLineRepositoryPort baselineRepository,
            CostSummaryRepositoryPort costSummaryRepository,
            ProductionOrderSupport support
    ) {
        this.costing = costing;
        this.baselineRepository = baselineRepository;
        this.costSummaryRepository = costSummaryRepository;
        this.support = support;
    }

    @Transactional
    public ProductionOrder execute(ProductionOrder order) {
        if (order == null || order.isEstimatesFrozen()) {
            return order;
        }
        costing.attach(order);
        costing.syncQuotedPrice(order);

        LocalDateTime now = support.now();
        List<CostBaselineLine> lines = buildBaseline(order, now);
        baselineRepository.replaceAllForOrder(order.getCompanyId(), order.getProductionOrderId(), lines);
        costSummaryRepository.markEstimatesFrozen(order.getProductionOrderId(), order.getCompanyId());

        order.setEstimatesFrozenAt(now);
        order.setUpdatedAt(now);
        return support.repository().saveRoot(order);
    }

    static List<CostBaselineLine> buildBaseline(ProductionOrder order, LocalDateTime frozenAt) {
        List<CostBaselineLine> lines = new ArrayList<>();
        String companyId = order.getCompanyId();
        String orderId = order.getProductionOrderId();

        if (order.getPaperRows() != null) {
            Map<String, List<PaperRow>> rowsByPlate = new LinkedHashMap<>();
            for (PaperRow row : order.getPaperRows()) {
                String plateId = row.getPlateId();
                if (plateId == null || plateId.isBlank()) {
                    plateId = row.getPaperRowId();
                }
                if (plateId == null || plateId.isBlank()) {
                    continue;
                }
                rowsByPlate.computeIfAbsent(plateId, ignored -> new ArrayList<>()).add(row);
            }
            for (Map.Entry<String, List<PaperRow>> entry : rowsByPlate.entrySet()) {
                CostBaselineLine paperLine = SyncFrozenPaperBaselines.buildPaperBaselineForPlate(
                        order, entry.getKey(), entry.getValue(), frozenAt);
                if (paperLine != null) {
                    lines.add(paperLine);
                }
            }
            for (PaperRow row : order.getPaperRows()) {
                BigDecimal qty = BigDecimal.valueOf(row.getCalculatedSheetsCount() == null ? 0 : row.getCalculatedSheetsCount());
                BigDecimal cutTotal = money(row.getTotalCutValue());
                if (cutTotal.signum() > 0) {
                    BigDecimal cutUnit = qty.signum() > 0
                            ? cutTotal.divide(qty, 4, RoundingMode.HALF_UP)
                            : cutTotal;
                    String cutName = cutSupplyName(order, row);
                    String cutRef = row.getPlateId() != null && !row.getPlateId().isBlank()
                            ? row.getPlateId()
                            : row.getPaperRowId();
                    lines.add(CostBaselineLine.of(
                            companyId, orderId, StationPhase.CORTE_PAPEL.getApiValue(), "CUT",
                            cutRef,
                            cutName,
                            qty.signum() > 0 ? qty : BigDecimal.ONE,
                            cutUnit,
                            frozenAt));
                }
            }
        }

        if (order.getPrepress() != null) {
            if (money(order.getPrepress().getDesignCost()).signum() > 0) {
                lines.add(CostBaselineLine.of(
                        companyId, orderId, StationPhase.PREPRENSA.getApiValue(), "DESIGN",
                        null, "Diseño", BigDecimal.ONE, money(order.getPrepress().getDesignCost()), frozenAt));
            }
            if (money(order.getPrepress().getNewPlateCost()).signum() > 0) {
                lines.add(CostBaselineLine.of(
                        companyId, orderId, StationPhase.PREPRENSA.getApiValue(), "NEW_PLATE",
                        null, "Plancha nueva", BigDecimal.ONE, money(order.getPrepress().getNewPlateCost()), frozenAt));
            }
            if (money(order.getPrepress().getAssemblyPriceCost()).signum() > 0) {
                String assemblyName = order.getPrepress().getAssemblyPriceName();
                lines.add(CostBaselineLine.of(
                        companyId, orderId, StationPhase.PREPRENSA.getApiValue(), "ASSEMBLY",
                        order.getPrepress().getAssemblyPriceId(),
                        assemblyName == null || assemblyName.isBlank() ? "Montaje" : assemblyName,
                        BigDecimal.ONE,
                        money(order.getPrepress().getAssemblyPriceCost()),
                        frozenAt));
            }
        }
        if (order.getPlates() != null) {
            for (Plate plate : order.getPlates()) {
                int count = plate.getPlatesCount() == null ? 0 : plate.getPlatesCount();
                if (count <= 0) {
                    continue;
                }
                lines.add(CostBaselineLine.of(
                        companyId, orderId, StationPhase.PREPRENSA.getApiValue(), "PLATE",
                        plate.getPlateId(),
                        plate.getPlateName() == null || plate.getPlateName().isBlank() ? "Plancha" : plate.getPlateName(),
                        BigDecimal.valueOf(count),
                        money(plate.getPlatePrice()),
                        frozenAt));
            }
        }

        if (order.getPrints() != null) {
            for (PrintConfig print : order.getPrints()) {
                BigDecimal inkTotal = printInkTotal(print);
                if (inkTotal.signum() <= 0) {
                    continue;
                }
                String sourceRef = print.getPlateId() != null && !print.getPlateId().isBlank()
                        ? print.getPlateId()
                        : print.getPrintId();
                lines.add(CostBaselineLine.of(
                        companyId,
                        orderId,
                        StationPhase.IMPRESION.getApiValue(),
                        "INK",
                        sourceRef,
                        inkSupplyName(order, print),
                        BigDecimal.ONE,
                        inkTotal,
                        frozenAt));
            }
        }

        if (order.getPostpressRecords() != null) {
            for (PostpressRecord record : order.getPostpressRecords()) {
                if (record.getLines() == null) {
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
                    int pieces = line.getGoodSizes() == null ? 0 : line.getGoodSizes();
                    BigDecimal qty = pieces > 0 ? BigDecimal.valueOf(pieces) : BigDecimal.ONE;
                    BigDecimal unit = pieces > 0
                            ? charged.divide(qty, 4, RoundingMode.HALF_UP)
                            : charged;
                    String name = line.getItemName() == null || line.getItemName().isBlank()
                            ? "Postprensa"
                            : line.getItemName();
                    lines.add(CostBaselineLine.of(
                            companyId, orderId, phase, "POSTPRESS",
                            line.getLineId(), name, qty, unit, frozenAt));
                }
            }
        }

        if (order.getMachineUsages() != null) {
            for (MachineUsage usage : order.getMachineUsages()) {
                BigDecimal cost = money(usage.getEstimatedMachineCost());
                if (cost.signum() <= 0) {
                    continue;
                }
                lines.add(CostBaselineLine.of(
                        companyId, orderId, usage.getPhase(), "MACHINE",
                        usage.getMachineUsageId(),
                        usage.getMachineNameSnapshot() == null ? "Máquina" : usage.getMachineNameSnapshot(),
                        BigDecimal.ONE,
                        cost,
                        frozenAt));
            }
        }

        if (order.getWasteRecords() != null) {
            for (WasteRecord waste : order.getWasteRecords()) {
                if ("desperdicio".equals(waste.getWasteCategory())) {
                    continue;
                }
                BigDecimal cost = money(waste.getPlannedCost());
                if (cost.signum() <= 0) {
                    continue;
                }
                BigDecimal qty = money(waste.getPlannedQuantity());
                BigDecimal unit = qty.signum() > 0
                        ? money(waste.getUnitCostSnapshot())
                        : cost;
                lines.add(CostBaselineLine.of(
                        companyId, orderId, waste.getPhase(), "WASTE",
                        waste.getWasteRecordId(),
                        waste.getWasteCategory() == null ? "Merma" : waste.getWasteCategory(),
                        qty.signum() > 0 ? qty : BigDecimal.ONE,
                        unit,
                        frozenAt));
            }
        }

        return lines;
    }

    private static String cutSupplyName(ProductionOrder order, PaperRow row) {
        String plateName = null;
        if (row.getPlateId() != null && order.getPlates() != null) {
            for (Plate plate : order.getPlates()) {
                if (row.getPlateId().equals(plate.getPlateId())) {
                    plateName = plate.getPlateName();
                    break;
                }
            }
        }
        String cutLayout = row.getCutLayoutName();
        String cutPart = cutLayout == null || cutLayout.isBlank() ? "Corte" : cutLayout.trim();
        if (plateName != null && !plateName.isBlank()) {
            return plateName.trim() + " · " + cutPart;
        }
        return cutPart;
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
