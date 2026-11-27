package com.inkcore.domain.productionorder.service;

import com.inkcore.domain.productionorder.model.ActualCostLine;
import com.inkcore.domain.productionorder.model.CostBaselineLine;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Varianza clásica precio vs cantidad entre baseline congelado y costos reales.
 * total = precio + cantidad; ganancia de planta = estimado − real (signo inverso a totalVariance).
 */
public final class CostVarianceCalculator {

    private CostVarianceCalculator() {
    }

    public record LineVariance(
            String phase,
            String baselineLineId,
            String actualLineId,
            String supplyName,
            BigDecimal estimatedQuantity,
            BigDecimal estimatedUnitCost,
            BigDecimal estimatedTotal,
            BigDecimal actualQuantity,
            BigDecimal actualUnitCost,
            BigDecimal actualTotal,
            BigDecimal priceVariance,
            BigDecimal quantityVariance,
            BigDecimal totalVariance
    ) {
    }

    public record PhaseVariance(
            String phase,
            BigDecimal estimatedTotal,
            BigDecimal actualTotal,
            BigDecimal priceVariance,
            BigDecimal quantityVariance,
            BigDecimal totalVariance,
            BigDecimal stageGain
    ) {
    }

    public record OrderVariance(
            List<LineVariance> lines,
            List<PhaseVariance> phases,
            BigDecimal estimatedTotal,
            BigDecimal actualTotal,
            BigDecimal priceVariance,
            BigDecimal quantityVariance,
            BigDecimal totalVariance,
            BigDecimal stageGain
    ) {
    }

    public static OrderVariance compare(List<CostBaselineLine> baseline, List<ActualCostLine> actuals) {
        List<CostBaselineLine> base = baseline == null ? List.of() : baseline;
        List<ActualCostLine> acts = actuals == null ? List.of() : actuals;

        Map<String, CostBaselineLine> byId = new LinkedHashMap<>();
        for (CostBaselineLine line : base) {
            byId.put(line.getProductionOrderCostBaselineLineId(), line);
        }

        List<LineVariance> lines = new ArrayList<>();
        Set<String> matchedBaseline = acts.stream()
                .map(ActualCostLine::getBaselineLineId)
                .filter(Objects::nonNull)
                .filter(id -> !id.isBlank())
                .collect(Collectors.toSet());

        for (ActualCostLine actual : acts) {
            CostBaselineLine linked = actual.getBaselineLineId() == null || actual.getBaselineLineId().isBlank()
                    ? null
                    : byId.get(actual.getBaselineLineId());
            lines.add(linked == null ? unlinked(actual) : linked(linked, actual));
        }

        for (CostBaselineLine line : base) {
            if (matchedBaseline.contains(line.getProductionOrderCostBaselineLineId())) {
                continue;
            }
            // Solo material/insumos en captura real; máquina/merma siguen otros canales.
            if ("MACHINE".equals(line.getLineKind()) || "WASTE".equals(line.getLineKind())) {
                continue;
            }
            lines.add(pendingBaseline(line));
        }

        Map<String, List<LineVariance>> byPhase = new LinkedHashMap<>();
        for (LineVariance line : lines) {
            byPhase.computeIfAbsent(line.phase(), key -> new ArrayList<>()).add(line);
        }

        List<PhaseVariance> phases = new ArrayList<>();
        BigDecimal est = BigDecimal.ZERO;
        BigDecimal act = BigDecimal.ZERO;
        BigDecimal price = BigDecimal.ZERO;
        BigDecimal qty = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<String, List<LineVariance>> entry : byPhase.entrySet()) {
            BigDecimal pEst = BigDecimal.ZERO;
            BigDecimal pAct = BigDecimal.ZERO;
            BigDecimal pPrice = BigDecimal.ZERO;
            BigDecimal pQty = BigDecimal.ZERO;
            BigDecimal pTotal = BigDecimal.ZERO;
            for (LineVariance line : entry.getValue()) {
                pEst = pEst.add(nz(line.estimatedTotal()));
                pAct = pAct.add(nz(line.actualTotal()));
                pPrice = pPrice.add(nz(line.priceVariance()));
                pQty = pQty.add(nz(line.quantityVariance()));
                pTotal = pTotal.add(nz(line.totalVariance()));
            }
            phases.add(new PhaseVariance(
                    entry.getKey(),
                    money(pEst),
                    money(pAct),
                    money(pPrice),
                    money(pQty),
                    money(pTotal),
                    money(pEst.subtract(pAct))
            ));
            est = est.add(pEst);
            act = act.add(pAct);
            price = price.add(pPrice);
            qty = qty.add(pQty);
            total = total.add(pTotal);
        }

        return new OrderVariance(
                List.copyOf(lines),
                List.copyOf(phases),
                money(est),
                money(act),
                money(price),
                money(qty),
                money(total),
                money(est.subtract(act))
        );
    }

    private static LineVariance linked(CostBaselineLine baseline, ActualCostLine actual) {
        BigDecimal estQty = nz(baseline.getQuantity());
        BigDecimal estUnit = nz(baseline.getUnitCost());
        BigDecimal estTotal = nz(baseline.getTotalCost());
        BigDecimal actQty = nz(actual.getQuantity());
        BigDecimal actUnit = nz(actual.getUnitCost());
        BigDecimal actTotal = nz(actual.getTotalCost());
        BigDecimal priceVar = money(estQty.multiply(actUnit.subtract(estUnit)));
        BigDecimal qtyVar = money(estUnit.multiply(actQty.subtract(estQty)));
        return new LineVariance(
                actual.getPhase() != null ? actual.getPhase() : baseline.getPhase(),
                baseline.getProductionOrderCostBaselineLineId(),
                actual.getProductionOrderActualCostLineId(),
                actual.getSupplyName() != null ? actual.getSupplyName() : baseline.getSupplyName(),
                money4(estQty),
                money4(estUnit),
                money(estTotal),
                money4(actQty),
                money4(actUnit),
                money(actTotal),
                priceVar,
                qtyVar,
                money(actTotal.subtract(estTotal))
        );
    }

    private static LineVariance unlinked(ActualCostLine actual) {
        BigDecimal actTotal = nz(actual.getTotalCost());
        return new LineVariance(
                actual.getPhase(),
                null,
                actual.getProductionOrderActualCostLineId(),
                actual.getSupplyName(),
                BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP),
                BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP),
                money(BigDecimal.ZERO),
                money4(actual.getQuantity()),
                money4(actual.getUnitCost()),
                money(actTotal),
                money(actTotal),
                money(BigDecimal.ZERO),
                money(actTotal)
        );
    }

    private static LineVariance pendingBaseline(CostBaselineLine baseline) {
        BigDecimal estTotal = nz(baseline.getTotalCost());
        return new LineVariance(
                baseline.getPhase(),
                baseline.getProductionOrderCostBaselineLineId(),
                null,
                baseline.getSupplyName(),
                money4(baseline.getQuantity()),
                money4(baseline.getUnitCost()),
                money(estTotal),
                BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP),
                BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP),
                money(BigDecimal.ZERO),
                money(BigDecimal.ZERO),
                money(estTotal.negate()),
                money(estTotal.negate())
        );
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static BigDecimal money(BigDecimal value) {
        return nz(value).setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal money4(BigDecimal value) {
        return nz(value).setScale(4, RoundingMode.HALF_UP);
    }
}
