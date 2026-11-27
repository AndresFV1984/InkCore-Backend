package com.inkcore.domain.productionorder.service;

import com.inkcore.domain.productionorder.model.ActualCostLine;
import com.inkcore.domain.productionorder.model.CostBaselineLine;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CostVarianceCalculatorTest {

    @Test
    void splitsPriceAndQuantityVarianceOnLinkedLines() {
        CostBaselineLine baseline = CostBaselineLine.of(
                "c1", "op1", "corte-papel", "PAPER", "row-1", "Bond 75",
                new BigDecimal("100"), new BigDecimal("50"), LocalDateTime.now());
        ActualCostLine actual = new ActualCostLine();
        actual.setProductionOrderActualCostLineId("act-1");
        actual.setPhase("corte-papel");
        actual.setBaselineLineId(baseline.getProductionOrderCostBaselineLineId());
        actual.setSupplyName("Bond 75");
        actual.setQuantity(new BigDecimal("110"));
        actual.setUnitCost(new BigDecimal("40"));
        actual.recalculateTotal();
        actual.setCostDate(LocalDate.now());

        CostVarianceCalculator.OrderVariance variance = CostVarianceCalculator.compare(List.of(baseline), List.of(actual));

        // price: 100*(40-50) = -1000; qty: 50*(110-100) = 500; total act-est = 4400-5000 = -600
        assertEquals(0, new BigDecimal("-1000.00").compareTo(variance.priceVariance()));
        assertEquals(0, new BigDecimal("500.00").compareTo(variance.quantityVariance()));
        assertEquals(0, new BigDecimal("-600.00").compareTo(variance.totalVariance()));
        assertEquals(0, new BigDecimal("600.00").compareTo(variance.stageGain()));
        assertEquals(1, variance.phases().size());
        assertEquals("corte-papel", variance.phases().get(0).phase());
    }

    @Test
    void treatsUnlinkedActualAsPriceVariance() {
        ActualCostLine actual = new ActualCostLine();
        actual.setProductionOrderActualCostLineId("act-2");
        actual.setPhase("impresion");
        actual.setSupplyName("Tinta pantone");
        actual.setQuantity(new BigDecimal("2"));
        actual.setUnitCost(new BigDecimal("15000"));
        actual.recalculateTotal();

        CostVarianceCalculator.OrderVariance variance = CostVarianceCalculator.compare(List.of(), List.of(actual));
        assertEquals(0, new BigDecimal("30000.00").compareTo(variance.priceVariance()));
        assertEquals(0, new BigDecimal("0.00").compareTo(variance.quantityVariance()));
        assertEquals(0, new BigDecimal("-30000.00").compareTo(variance.stageGain()));
    }
}
