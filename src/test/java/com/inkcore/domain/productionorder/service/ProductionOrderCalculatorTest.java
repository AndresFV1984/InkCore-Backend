package com.inkcore.domain.productionorder.service;

import com.inkcore.domain.productionorder.model.BillingDetails;
import com.inkcore.domain.productionorder.model.DiscountType;
import com.inkcore.domain.productionorder.model.FlipType;
import com.inkcore.domain.productionorder.model.OutsourcedStage;
import com.inkcore.domain.productionorder.model.PaperRow;
import com.inkcore.domain.productionorder.model.PostpressLine;
import com.inkcore.domain.productionorder.model.PostpressRecord;
import com.inkcore.domain.productionorder.model.PostpressType;
import com.inkcore.domain.productionorder.model.PrepressDetails;
import com.inkcore.domain.productionorder.model.PrintConfig;
import com.inkcore.domain.productionorder.model.PrintEntry;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.model.ProductionOrderStage;
import com.inkcore.domain.thousandrate.model.ThousandRate;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductionOrderCalculatorTest {

    @Test
    void calculateGoodSizesUsesIntegerDivision() {
        assertEquals(250, ProductionOrderCalculator.calculateGoodSizes(1000, 4));
    }

    @Test
    void calculateThousandsUsesMinWhenBelowThreshold() {
        ThousandRate rate = ThousandRate.reconstitute(
                "r1", "c1", "Basico", "CMYK", 1000,
                new BigDecimal("100.00"), true, 500,
                new BigDecimal("0.50"), new BigDecimal("0.30"),
                new BigDecimal("10.00"), new BigDecimal("20.00"),
                false, LocalDate.of(2026, 1, 1)
        );
        assertEquals(new BigDecimal("0.50"), ProductionOrderCalculator.calculateThousands(100, rate));
    }

    @Test
    void postpressAppliesMinCost() {
        BigDecimal calculated = ProductionOrderCalculator.calculatePostpressPrice(
                new BigDecimal("0.10"), new BigDecimal("2.00"), 10);
        assertEquals(new BigDecimal("2.00"), calculated);
        assertTrue(ProductionOrderCalculator.appliesMinCost(calculated, new BigDecimal("5.00")));
        assertFalse(ProductionOrderCalculator.appliesMinCost(calculated, new BigDecimal("1.00")));
    }

    @Test
    void inkCountsMatchColors() {
        assertTrue(ProductionOrderCalculator.inkCountsMatchColors(2, 2, "4 COLORES"));
        assertFalse(ProductionOrderCalculator.inkCountsMatchColors(1, 1, "4"));
        assertTrue(ProductionOrderCalculator.inkCountsMatchColors(4, 4, "4", true));
        assertFalse(ProductionOrderCalculator.inkCountsMatchColors(4, 0, "4", true));
        assertFalse(ProductionOrderCalculator.inkCountsMatchColors(4, 1, "4", true));
    }

    @Test
    void resolveFlipPriceFallsBackToBase() {
        BigDecimal price = ProductionOrderCalculator.resolveFlipPrice(
                FlipType.GRIPPER_FLIP,
                new BigDecimal("100"),
                null,
                new BigDecimal("130")
        );
        assertEquals(new BigDecimal("100"), price);
    }

    @Test
    void calculateTotalToCharge_returnsNullWhenNoCostData() {
        ProductionOrder order = ProductionOrder.reconstitute();
        assertNull(ProductionOrderCalculator.calculateTotalToCharge(order));
    }

    @Test
    void calculateTotalToCharge_sumsStagesAndAppliesBillingDiscount() {
        ProductionOrder order = ProductionOrder.reconstitute();

        PrepressDetails prepress = new PrepressDetails();
        prepress.setTotalPlatesValue(new BigDecimal("1000000.00"));
        order.setPrepress(prepress);

        PaperRow row = new PaperRow();
        row.setTotalPaperValue(new BigDecimal("400000.00"));
        row.setTotalCutValue(new BigDecimal("100000.00"));
        order.setPaperRows(List.of(row));

        BillingDetails billing = new BillingDetails();
        billing.setBillingDiscountType(DiscountType.PERCENT);
        billing.setBillingDiscountValue(new BigDecimal("10"));
        order.setBilling(billing);

        assertEquals(new BigDecimal("1350000.00"), ProductionOrderCalculator.calculateTotalToCharge(order));
    }

    @Test
    void calculateTotalToCharge_appliesStageAndPrintDiscountsOnlyToTheirSubtotals() {
        ProductionOrder order = ProductionOrder.reconstitute();
        order.setCompanyId("co-1");
        order.setProductionOrderId("op-1");

        PrepressDetails prepress = new PrepressDetails();
        prepress.setTotalPlatesValue(new BigDecimal("1000000.00"));
        order.setPrepress(prepress);

        PaperRow row = new PaperRow();
        row.setTotalPaperValue(new BigDecimal("400000.00"));
        row.setTotalCutValue(new BigDecimal("100000.00"));
        order.setPaperRows(List.of(row));
        order.upsertStageDiscount(ProductionOrderStage.CUTTING, DiscountType.PERCENT, new BigDecimal("10"));

        PrintConfig print = new PrintConfig();
        PrintEntry entry = new PrintEntry();
        entry.setBasicPrintingPrice(new BigDecimal("200000.00"));
        print.setEntries(List.of(entry));
        print.setPrintingDiscountType(DiscountType.PERCENT);
        print.setPrintingDiscountValue(new BigDecimal("50"));
        order.setPrints(List.of(print));

        PostpressRecord finished = new PostpressRecord();
        finished.setType(PostpressType.FINISHED_PRODUCT);
        PostpressLine finishedLine = new PostpressLine();
        finishedLine.setChargedPrice(new BigDecimal("300000.00"));
        finished.setLines(List.of(finishedLine));
        order.setPostpressRecords(List.of(finished));
        order.upsertStageDiscount(
                ProductionOrderStage.FINISHED_PRODUCTS,
                DiscountType.AMOUNT,
                new BigDecimal("50000.00")
        );

        // preprensa 1_000_000
        // corte 500_000 - 10% = 450_000
        // impresión 200_000 - 50% = 100_000  (descuento solo sobre impresión, no sobre el acumulado)
        // terminados 300_000 - 50_000 = 250_000
        assertEquals(new BigDecimal("1800000.00"), ProductionOrderCalculator.calculateTotalToCharge(order));
    }

    @Test
    void amountToCollectAddsNegotiatedAdditionsWithoutChangingProductionTotal() {
        ProductionOrder order = ProductionOrder.reconstitute();
        PrepressDetails prepress = new PrepressDetails();
        prepress.setTotalPlatesValue(new BigDecimal("1500000.00"));
        order.setPrepress(prepress);
        order.setNegotiatedAdditionsTotal(new BigDecimal("180000.00"));

        assertEquals(new BigDecimal("1500000.00"), ProductionOrderCalculator.calculateTotalToCharge(order));
        assertEquals(new BigDecimal("1680000.00"), ProductionOrderCalculator.calculateAmountToCollect(order));
    }

    @Test
    void amountToCollectIsNullWhenThereIsNoCostAndNoAddition() {
        assertNull(ProductionOrderCalculator.calculateAmountToCollect(ProductionOrder.reconstitute()));
    }

    @Test
    void calculateTotalToCharge_usesOutsourcedSellPriceInsteadOfInternalStageCharge() {
        ProductionOrder order = ProductionOrder.reconstitute();
        order.setCompanyId("co-1");
        order.setProductionOrderId("op-1");

        PrepressDetails prepress = new PrepressDetails();
        prepress.setTotalPlatesValue(new BigDecimal("1000000.00"));
        order.setPrepress(prepress);

        PostpressRecord finished = new PostpressRecord();
        finished.setType(PostpressType.FINISHED_PRODUCT);
        PostpressLine finishedLine = new PostpressLine();
        finishedLine.setChargedPrice(new BigDecimal("500000.00"));
        finished.setLines(List.of(finishedLine));
        order.setPostpressRecords(List.of(finished));

        order.upsertOutsourcedStage(OutsourcedStage.of(
                "co-1",
                "op-1",
                ProductionOrderStage.FINISHED_PRODUCTS,
                true,
                new BigDecimal("200000.00"),
                new BigDecimal("50.00"),
                null,
                null,
                "Proveedor UV",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        ));

        // preprensa 1_000_000 + terminados tercerizados 300_000 (no 500_000 internos)
        assertEquals(new BigDecimal("1300000.00"), ProductionOrderCalculator.calculateTotalToCharge(order));
    }
}
