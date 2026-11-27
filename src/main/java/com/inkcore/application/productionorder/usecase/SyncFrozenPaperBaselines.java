package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.productionorder.model.CostBaselineLine;
import com.inkcore.domain.productionorder.model.PaperRow;
import com.inkcore.domain.productionorder.model.Plate;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.ports.out.CostBaselineLineRepositoryPort;
import com.inkcore.domain.station.model.StationPhase;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

/**
 * Tras congelar estimados, asegura una línea PAPER por plancha con corte configurado.
 */
@Component
public class SyncFrozenPaperBaselines {

    private final CostBaselineLineRepositoryPort baselineRepository;
    private final ProductionOrderSupport support;

    public SyncFrozenPaperBaselines(
            CostBaselineLineRepositoryPort baselineRepository,
            ProductionOrderSupport support
    ) {
        this.baselineRepository = baselineRepository;
        this.support = support;
    }

    public List<CostBaselineLine> ensureMissingPaper(
            ProductionOrder order,
            List<CostBaselineLine> currentBaseline
    ) {
        if (order == null || !order.isEstimatesFrozen() || order.getPaperRows() == null || order.getPaperRows().isEmpty()) {
            return currentBaseline == null ? List.of() : currentBaseline;
        }

        Set<String> coveredRefs = new HashSet<>();
        if (currentBaseline != null) {
            for (CostBaselineLine line : currentBaseline) {
                if (!"PAPER".equals(line.getLineKind())) {
                    continue;
                }
                String ref = line.getSourceRefId();
                if (ref == null || ref.isBlank()) {
                    // PAPER legado agregado sin ref: no cubre planchas individuales.
                    continue;
                }
                String supply = line.getSupplyName() == null ? "" : line.getSupplyName().trim();
                // "Papel" genérico con ref opaca tampoco bloquea sync por plancha.
                if (("Papel".equalsIgnoreCase(supply) || "Paper".equalsIgnoreCase(supply))
                        && !isKnownPaperRef(order, ref)) {
                    continue;
                }
                coveredRefs.add(ref);
            }
        }

        // Si ya hay PAPER por paperRowId, marcar también su plateId como cubierto.
        for (PaperRow row : order.getPaperRows()) {
            String rowId = row.getPaperRowId();
            String plateId = row.getPlateId();
            if (rowId != null && coveredRefs.contains(rowId) && plateId != null && !plateId.isBlank()) {
                coveredRefs.add(plateId);
            }
        }

        LocalDateTime frozenAt = order.getEstimatesFrozenAt() != null ? order.getEstimatesFrozenAt() : support.now();
        Map<String, List<PaperRow>> rowsByPlate = groupRowsByPlate(order.getPaperRows());
        List<CostBaselineLine> missing = new ArrayList<>();

        for (Map.Entry<String, List<PaperRow>> entry : rowsByPlate.entrySet()) {
            String plateId = entry.getKey();
            List<PaperRow> rows = entry.getValue();
            if (plateId.isBlank() || coveredRefs.contains(plateId)) {
                continue;
            }
            boolean rowAlreadyCovered = rows.stream()
                    .map(PaperRow::getPaperRowId)
                    .anyMatch(id -> id != null && coveredRefs.contains(id));
            if (rowAlreadyCovered) {
                continue;
            }
            CostBaselineLine paperLine = buildPaperBaselineForPlate(order, plateId, rows, frozenAt);
            if (paperLine != null) {
                missing.add(paperLine);
                coveredRefs.add(plateId);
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

    /** Una línea PAPER por plancha (suma el papel de sus filas de corte). */
    static CostBaselineLine buildPaperBaselineForPlate(
            ProductionOrder order,
            String plateId,
            List<PaperRow> rows,
            LocalDateTime frozenAt
    ) {
        BigDecimal paperTotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal sheetsTotal = BigDecimal.ZERO;
        boolean hasConfiguredRow = false;

        for (PaperRow row : rows) {
            PaperAmount amount = resolvePaperAmount(row);
            if (amount == null) {
                continue;
            }
            hasConfiguredRow = true;
            paperTotal = paperTotal.add(amount.total());
            sheetsTotal = sheetsTotal.add(amount.quantity());
        }

        if (!hasConfiguredRow) {
            return null;
        }

        BigDecimal paperQty = sheetsTotal.signum() > 0 ? sheetsTotal : BigDecimal.ONE;
        BigDecimal paperUnit = paperTotal.signum() > 0
                ? paperTotal.divide(paperQty, 4, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);

        return CostBaselineLine.of(
                order.getCompanyId(),
                order.getProductionOrderId(),
                StationPhase.CORTE_PAPEL.getApiValue(),
                "PAPER",
                plateId,
                paperSupplyName(order, plateId, rows),
                paperQty,
                paperUnit,
                frozenAt
        );
    }

    /** Compatibilidad: construye PAPER desde una sola fila. */
    static CostBaselineLine buildPaperBaseline(
            ProductionOrder order,
            PaperRow row,
            LocalDateTime frozenAt
    ) {
        String plateId = row.getPlateId();
        if (plateId == null || plateId.isBlank()) {
            plateId = row.getPaperRowId();
        }
        return buildPaperBaselineForPlate(order, plateId, List.of(row), frozenAt);
    }

    private static Map<String, List<PaperRow>> groupRowsByPlate(List<PaperRow> rows) {
        Map<String, List<PaperRow>> byPlate = new LinkedHashMap<>();
        for (PaperRow row : rows) {
            String plateId = row.getPlateId();
            if (plateId == null || plateId.isBlank()) {
                plateId = row.getPaperRowId();
            }
            if (plateId == null || plateId.isBlank()) {
                continue;
            }
            byPlate.computeIfAbsent(plateId, ignored -> new ArrayList<>()).add(row);
        }
        return byPlate;
    }

    private static PaperAmount resolvePaperAmount(PaperRow row) {
        BigDecimal qty = BigDecimal.valueOf(row.getCalculatedSheetsCount() == null ? 0 : row.getCalculatedSheetsCount());
        BigDecimal paperTotal = firstPositive(row.getTotalPlantPaperValue(), row.getTotalPaperValue());
        if (paperTotal.signum() <= 0) {
            BigDecimal unit = firstPositive(row.getPlantSheetCost(), row.getSheetValue());
            if (qty.signum() > 0 && unit.signum() > 0) {
                paperTotal = qty.multiply(unit).setScale(2, RoundingMode.HALF_UP);
            }
        }

        boolean configured = (row.getPaperId() != null && !row.getPaperId().isBlank())
                || (row.getPaperName() != null && !row.getPaperName().isBlank())
                || qty.signum() > 0
                || paperTotal.signum() > 0;

        if (!configured) {
            return null;
        }

        BigDecimal paperQty = qty.signum() > 0 ? qty : BigDecimal.ONE;
        return new PaperAmount(paperQty, paperTotal);
    }

    static String paperSupplyName(ProductionOrder order, String plateId, List<PaperRow> rows) {
        String plateName = resolvePlateName(order, plateId);
        if (plateName != null) {
            return plateName + " · Papel";
        }
        for (PaperRow row : rows) {
            String paperName = row.getPaperName();
            if (paperName != null && !paperName.isBlank()) {
                return paperName.trim() + " · Papel";
            }
        }
        return "Papel";
    }

    private static boolean isKnownPaperRef(ProductionOrder order, String ref) {
        if (ref == null || ref.isBlank() || order.getPaperRows() == null) {
            return false;
        }
        for (PaperRow row : order.getPaperRows()) {
            if (ref.equals(row.getPaperRowId())) {
                return true;
            }
            String plateId = row.getPlateId();
            if (plateId != null && !plateId.isBlank() && ref.equals(plateId)) {
                return true;
            }
        }
        if (order.getPlates() != null) {
            for (Plate plate : order.getPlates()) {
                if (ref.equals(plate.getPlateId())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String resolvePlateName(ProductionOrder order, String plateId) {
        if (plateId == null || plateId.isBlank() || order.getPlates() == null) {
            return null;
        }
        for (Plate plate : order.getPlates()) {
            if (plateId.equals(plate.getPlateId())) {
                String name = plate.getPlateName();
                if (name != null && !name.isBlank()) {
                    return name.trim();
                }
                return null;
            }
        }
        return null;
    }

    private static BigDecimal firstPositive(BigDecimal primary, BigDecimal fallback) {
        if (primary != null && primary.signum() > 0) {
            return money(primary);
        }
        return money(fallback);
    }

    private static BigDecimal money(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private record PaperAmount(BigDecimal quantity, BigDecimal total) {
    }
}
