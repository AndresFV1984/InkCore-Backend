package com.inkcore.domain.postpressrate.service;

import com.inkcore.domain.postpressrate.model.PostpressThousandRate;
import com.inkcore.domain.productionorder.model.PostpressType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PostpressThousandChargeCalculatorTest {

    private static PostpressThousandRate tier(String id, String group, String item, int from, Integer to, String value) {
        return new PostpressThousandRate(id, group, "c1", PostpressType.FINISHED_PRODUCT, item, "Tarifa " + group,
                from, to, new BigDecimal(value), true, LocalDate.of(2026, 12, 12), false);
    }

    private static final List<PostpressThousandRate> RATES = List.of(
            tier("g1", "gen", null, 1, 1000, "20000"),
            tier("g2", "gen", null, 1001, null, "15000"),
            tier("s1", "lam", "laminado", 1, 5000, "30000"),
            tier("s2", "lam", "laminado", 5001, null, "25000")
    );

    @Test
    void cobraTramosAcumuladosDelItem() {
        var charge = PostpressThousandChargeCalculator.calculate(RATES, "laminado", "Laminado", 7000);
        // 5 millares × 30.000 + 2 millares × 25.000
        assertEquals(new BigDecimal("200000"), charge.total());
        assertFalse(charge.generic());
        assertEquals("s1", charge.firstRateId());
        assertEquals(2, charge.tiers().size());
    }

    @Test
    void usaLaGenericaSiElItemNoTieneTarifa() {
        var charge = PostpressThousandChargeCalculator.calculate(RATES, "barniz", "Barniz", 2500);
        // 1 millar × 20.000 + 1,5 millares × 15.000
        assertEquals(new BigDecimal("42500"), charge.total());
        assertTrue(charge.generic());
    }

    @Test
    void aplicaCobroMinimoDeUnMillar() {
        var charge = PostpressThousandChargeCalculator.calculate(RATES, "laminado", "Laminado", 200);
        assertEquals(new BigDecimal("6000"), charge.calculated());
        assertEquals(new BigDecimal("30000"), charge.total());
        assertTrue(charge.minimumApplied());
    }

    @Test
    void sinTarifaLanzaMensaje() {
        var onlySpecific = RATES.stream().filter(r -> r.catalogItemId() != null).toList();
        assertThrows(PostpressThousandChargeCalculator.MissingThousandRateException.class,
                () -> PostpressThousandChargeCalculator.calculate(onlySpecific, "barniz", "Barniz", 1000));
    }

    @Test
    void conVariasTarifasDelItemUsaLaPreferidaSinMezclarTramos() {
        var otra = new PostpressThousandRate("o1", "otra", "c1", PostpressType.FINISHED_PRODUCT, "laminado",
                "A otra", 1, null, new BigDecimal("10000"), true, LocalDate.of(2026, 12, 12), false);
        var preferida = new PostpressThousandRate("p1", "pref", "c1", PostpressType.FINISHED_PRODUCT, "laminado",
                "Z preferida", 1, null, new BigDecimal("50000"), true, LocalDate.of(2026, 12, 12), true);
        var charge = PostpressThousandChargeCalculator.calculate(List.of(otra, preferida), "laminado", "Laminado", 2000);
        assertEquals("p1", charge.firstRateId());
        assertEquals(new BigDecimal("100000"), charge.total());
        assertEquals(1, charge.tiers().size());

        var sinPreferida = PostpressThousandChargeCalculator.calculate(
                List.of(otra, preferida.withPreferred(false)), "laminado", "Laminado", 2000);
        assertEquals("o1", sinPreferida.firstRateId());
    }
}
