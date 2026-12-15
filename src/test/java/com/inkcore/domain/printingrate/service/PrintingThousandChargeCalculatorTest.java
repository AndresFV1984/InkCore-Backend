package com.inkcore.domain.printingrate.service;

import com.inkcore.domain.printingrate.model.PrintingInkType;
import com.inkcore.domain.printingrate.model.PrintingThousandRate;
import com.inkcore.domain.productionorder.model.FlipType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PrintingThousandChargeCalculatorTest {

    private static PrintingThousandRate tier(String id, PrintingInkType ink, FlipType flip, int from, Integer to,
                                             String value, boolean state) {
        return new PrintingThousandRate(id, "g-" + ink + flip, "c1", ink, flip, "T " + ink + flip, from, to,
                new BigDecimal(value), state, LocalDate.now(), false);
    }

    private final List<PrintingThousandRate> rates = List.of(
            tier("b1", PrintingInkType.BASIC, FlipType.NO_FLIP, 1, 2000, "30000", true),
            tier("b2", PrintingInkType.BASIC, FlipType.NO_FLIP, 2001, null, "20000", true),
            tier("bp", PrintingInkType.BASIC, FlipType.GRIPPER_FLIP, 1, null, "45000", true),
            tier("x", PrintingInkType.BASIC, FlipType.SQUARE_FLIP, 1, null, "99000", false),
            tier("p1", PrintingInkType.PANTONE, FlipType.NO_FLIP, 1, null, "70000", true)
    );

    @Test
    void cobraTramosAcumuladosDeLaCombinacion() {
        var group = PrintingThousandChargeCalculator.activeFor(rates, PrintingInkType.BASIC, FlipType.NO_FLIP);
        var charge = PrintingThousandChargeCalculator.charge(group, 3500);
        // 2 millares × 30.000 + 1,5 × 20.000
        assertEquals(new BigDecimal("90000.00"), charge.total());
        assertEquals(new BigDecimal("3.50"), charge.thousands());
        assertEquals("b1", charge.firstRateId());
    }

    @Test
    void aplicaCobroMinimoDeUnMillar() {
        var group = PrintingThousandChargeCalculator.activeFor(rates, PrintingInkType.PANTONE, FlipType.NO_FLIP);
        assertEquals(new BigDecimal("70000.00"), PrintingThousandChargeCalculator.charge(group, 300).total());
    }

    @Test
    void ignoraInactivasYOtrasCombinaciones() {
        assertEquals(List.of(), PrintingThousandChargeCalculator.activeFor(rates, PrintingInkType.BASIC,
                FlipType.SQUARE_FLIP));
        assertNull(PrintingThousandChargeCalculator.charge(List.of(), 1000));
        var gripper = PrintingThousandChargeCalculator.activeFor(rates, PrintingInkType.BASIC, FlipType.GRIPPER_FLIP);
        assertEquals(new BigDecimal("90000.00"), PrintingThousandChargeCalculator.charge(gripper, 2000).total());
    }
}
