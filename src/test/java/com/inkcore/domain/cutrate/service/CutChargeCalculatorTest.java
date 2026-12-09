package com.inkcore.domain.cutrate.service;

import com.inkcore.domain.cutrate.model.CutRate;
import com.inkcore.domain.cutrate.service.CutChargeCalculator.CutCharge;
import com.inkcore.domain.cutrate.service.CutChargeCalculator.MissingCutRateException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CutChargeCalculatorTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 4);

    private static CutRate tier(String id, String type, int pkg, int sizesFrom, int sizesTo,
                                Integer from, Integer to, String value) {
        return CutRate.reconstitute(id, "c1", "Tramo " + id, sizesFrom, sizesTo, new BigDecimal(value), true, DAY,
                type, pkg, from, to);
    }

    /** Empaque 100: 1-500 a $15.000, 501-1.000 a $12.000, 1.001+ a $10.000. */
    private static List<CutRate> allTypesTiers(String type) {
        String p = type == null ? "all" : type;
        return List.of(
                tier(p + "-1", type, 100, 1, 10, 1, 500, "15000"),
                tier(p + "-2", type, 100, 1, 10, 501, 1000, "12000"),
                tier(p + "-3", type, 100, 1, 10, 1001, null, "10000"));
    }

    private static BigDecimal total(List<CutRate> rates, String type, int sheets) {
        return CutChargeCalculator.calculate(rates, type, "BOND", 100, 4, BigDecimal.valueOf(sheets)).total();
    }

    @Test
    void casoDelRequerimiento_600y1200Pliegos() {
        List<CutRate> rates = allTypesTiers(null);
        assertEquals(new BigDecimal("87000.00"), total(rates, null, 600));
        assertEquals(new BigDecimal("155000.00"), total(rates, null, 1200));
        CutCharge charge = CutChargeCalculator.calculate(rates, null, null, 100, 4, BigDecimal.valueOf(1200));
        assertEquals(3, charge.tiers().size());
        assertEquals(0, new BigDecimal("5").compareTo(charge.tiers().get(0).packages()));
        assertEquals(0, new BigDecimal("5").compareTo(charge.tiers().get(1).packages()));
        assertEquals(0, new BigDecimal("2").compareTo(charge.tiers().get(2).packages()));
        assertEquals(0, new BigDecimal("12").compareTo(charge.packages()));
    }

    @Test
    void empaquesFraccionariosYCobroMinimo() {
        List<CutRate> rates = allTypesTiers(null);
        // 650 pliegos = 6,5 empaques → 5 × 15.000 + 1,5 × 12.000 = 93.000
        assertEquals(new BigDecimal("93000.00"), total(rates, null, 650));
        // 50 pliegos = 0,5 empaques → 7.500, pero el mínimo es 1 empaque del primer tramo = 15.000
        CutCharge small = CutChargeCalculator.calculate(rates, null, null, 100, 4, BigDecimal.valueOf(50));
        assertEquals(new BigDecimal("15000.00"), small.total());
        assertTrue(small.minimumApplied());
        assertEquals(new BigDecimal("0.00"), total(rates, null, 0));
    }

    @Test
    void seleccion_tipoPropio_todos_sinMezclar_sinTipo() {
        List<CutRate> rates = new ArrayList<>(allTypesTiers(null));
        rates.add(tier("bond-1", "bond", 100, 1, 10, 1, null, "20000"));

        // Tipo propio: solo sus tramos (20.000 × 6 empaques), sin mezclar con "Todos".
        CutCharge bond = CutChargeCalculator.calculate(rates, "bond", "BOND", 100, 4, BigDecimal.valueOf(600));
        assertFalse(bond.allTypes());
        assertEquals(new BigDecimal("120000.00"), bond.total());
        assertEquals(1, bond.tiers().size());

        // Tipo sin tarifas propias: usa "Todos".
        CutCharge couche = CutChargeCalculator.calculate(rates, "couche", "COUCHE", 100, 4, BigDecimal.valueOf(600));
        assertTrue(couche.allTypes());
        assertEquals(new BigDecimal("87000.00"), couche.total());
        assertTrue(couche.warnings().isEmpty());

        // Papel sin tipo: "Todos" con advertencia.
        CutCharge sinTipo = CutChargeCalculator.calculate(rates, null, null, 100, 4, BigDecimal.valueOf(600));
        assertTrue(sinTipo.allTypes());
        assertTrue(sinTipo.warnings().get(0).contains("no tiene tipo"));
    }

    @Test
    void sinTarifa_empaqueDistinto_tamanosFuera_oTramoIncompleto() {
        List<CutRate> rates = allTypesTiers(null);
        MissingCutRateException ex = assertThrows(MissingCutRateException.class,
                () -> CutChargeCalculator.calculate(rates, "bond", "BOND", 500, 4, BigDecimal.valueOf(600)));
        assertTrue(ex.getMessage().contains("empaque de 500"));
        assertTrue(ex.getMessage().contains("Catálogos > Papel > Tarifas de corte"));
        assertThrows(MissingCutRateException.class,
                () -> CutChargeCalculator.calculate(rates, null, null, 100, 11, BigDecimal.valueOf(600)));
        // Tipo con tramos propios que no cubren los pliegos y sin tarifa general: error.
        List<CutRate> onlyShort = List.of(tier("bond-1", "bond", 100, 1, 10, 1, 500, "20000"));
        assertThrows(MissingCutRateException.class,
                () -> CutChargeCalculator.calculate(onlyShort, "bond", "BOND", 100, 4, BigDecimal.valueOf(600)));
    }

    @Test
    void continuidad_detectaHuecosCrucesYFinal() {
        assertTrue(CutChargeCalculator.validateGroups(allTypesTiers(null), id -> id).isEmpty());
        assertTrue(CutChargeCalculator.validateGroups(allTypesTiers("bond"), id -> "BOND").isEmpty());

        List<CutRate> broken = List.of(
                tier("a", null, 100, 1, 10, 2, 500, "15000"),
                tier("b", null, 100, 1, 10, 600, 900, "12000"),
                tier("c", null, 100, 1, 10, 850, 1000, "11000"));
        Map<String, List<String>> problems = CutChargeCalculator.validateGroups(broken, id -> id);
        List<String> issues = problems.values().iterator().next();
        assertTrue(issues.stream().anyMatch(i -> i.contains("desde 1")), issues.toString());
        assertTrue(issues.stream().anyMatch(i -> i.contains("Faltan los pliegos 501 a 599")), issues.toString());
        assertTrue(issues.stream().anyMatch(i -> i.contains("se cruzan")), issues.toString());
        assertTrue(issues.stream().anyMatch(i -> i.contains("sin \"Pliegos hasta\"")), issues.toString());
        assertTrue(problems.keySet().iterator().next().startsWith("Todos los tipos · empaque 100"));
    }

    @Test
    void tarifasMigradas_unTramoDe1EnAdelante_cobranComoAntes() {
        // Tarifa existente: empaque 500, un tramo sin límite → igual al cálculo proporcional anterior.
        CutRate legacy = CutRate.reconstitute("old", "c1", "Corte 3 a 4", 3, 4, new BigDecimal("15000"), true, DAY,
                null, 500, null, null);
        CutCharge charge = CutChargeCalculator.calculate(List.of(legacy), null, null, 500, 4, BigDecimal.valueOf(275));
        // 275 ÷ 500 × 15.000 = 8.250 (igual que pliegos × valor ÷ empaque).
        assertEquals(new BigDecimal("15000.00"), charge.total()); // mínimo 1 empaque
        CutCharge big = CutChargeCalculator.calculate(List.of(legacy), null, null, 500, 4, BigDecimal.valueOf(1100));
        assertEquals(new BigDecimal("33000.00"), big.total());
    }

    @Test
    void tarifaDelTipoQueNoCubreLosPliegos_usaLaDeTodosLosTipos() {
        List<CutRate> rates = new ArrayList<>(allTypesTiers(null));
        // BOND solo tiene 1 a 500 (incompleta): con 600 pliegos se usa "Todos los tipos" completa.
        rates.add(tier("bond-1", "bond", 100, 1, 10, 1, 500, "9000"));

        CutCharge viaBond = CutChargeCalculator.calculate(rates, "bond", "BOND", 100, 4, BigDecimal.valueOf(400));
        assertFalse(viaBond.allTypes());
        assertEquals(0, new BigDecimal("36000").compareTo(viaBond.total()));

        CutCharge fallback = CutChargeCalculator.calculate(rates, "bond", "BOND", 100, 4, BigDecimal.valueOf(600));
        assertTrue(fallback.allTypes());
        assertEquals(0, new BigDecimal("87000").compareTo(fallback.total()));
        assertTrue(fallback.warnings().stream().anyMatch(w -> w.contains("no cubre 600 pliegos")));

        // Sin tarifa general que lo cubra: mensaje con el tipo.
        MissingCutRateException ex = assertThrows(MissingCutRateException.class, () -> CutChargeCalculator.calculate(
                List.of(tier("bond-1", "bond", 100, 1, 10, 1, 500, "9000")), "bond", "BOND", 100, 4, BigDecimal.valueOf(600)));
        assertTrue(ex.getMessage().contains("BOND"));
    }
}
