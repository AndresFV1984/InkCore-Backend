package com.inkcore.domain.cutrate.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CutRateTableTest {

    private static CutRate rate(String id, int from, int to, String value, boolean active) {
        return CutRate.reconstitute(id, "company-1", "Corte " + from + " a " + to, from, to,
                new BigDecimal(value), active, LocalDate.of(2026, 1, 1));
    }

    @Test
    void encuentraLaTarifaActivaQueContieneElValor() {
        CutRateTable table = CutRateTable.of(List.of(
                rate("r1", 1, 2, "8000", true),
                rate("r2", 3, 4, "10000", true),
                rate("r3", 5, 8, "14000", true)
        ));
        assertEquals("r1", table.findActiveFor(2).orElseThrow().getCutRateId());
        assertEquals("r2", table.findActiveFor(4).orElseThrow().getCutRateId());
        assertEquals("r3", table.findActiveFor(5).orElseThrow().getCutRateId());
        assertTrue(table.findActiveFor(9).isEmpty());
        assertTrue(table.findActiveFor(0).isEmpty());
    }

    @Test
    void ignoraTarifasInactivas() {
        CutRateTable table = CutRateTable.of(List.of(rate("r1", 1, 4, "8000", false)));
        assertTrue(table.findActiveFor(2).isEmpty());
    }

    @Test
    void detectaRangosActivosCruzados() {
        CutRateTable table = CutRateTable.of(List.of(rate("r1", 1, 4, "8000", true)));
        assertTrue(table.findOverlapWith(rate("new", 4, 6, "9000", true)).isPresent());
        assertTrue(table.findOverlapWith(rate("new", 5, 6, "9000", true)).isEmpty());
        // Inactiva no entra en conflicto
        assertTrue(table.findOverlapWith(rate("new", 2, 3, "9000", false)).isEmpty());
        // Editar la misma tarifa no se cruza consigo misma
        assertTrue(table.findOverlapWith(rate("r1", 1, 5, "8000", true)).isEmpty());
    }

    @Test
    void validaCamposDeLaTarifa() {
        LocalDate today = LocalDate.of(2026, 1, 1);
        assertThrows(IllegalArgumentException.class,
                () -> CutRate.createNew("company-1", " ", 1, 2, BigDecimal.TEN, true, today));
        assertThrows(IllegalArgumentException.class,
                () -> CutRate.createNew("company-1", "A", 0, 2, BigDecimal.TEN, true, today));
        assertThrows(IllegalArgumentException.class,
                () -> CutRate.createNew("company-1", "A", 3, 2, BigDecimal.TEN, true, today));
        assertThrows(IllegalArgumentException.class,
                () -> CutRate.createNew("company-1", "A", 1, 2, BigDecimal.ZERO, true, today));
        CutRate ok = CutRate.createNew("company-1", "  Corte 3 a 4 ", 3, 4, new BigDecimal("10000"), true, today);
        assertEquals("Corte 3 a 4", ok.getName());
        assertEquals("3 a 4", ok.rangeLabel());
    }
}
