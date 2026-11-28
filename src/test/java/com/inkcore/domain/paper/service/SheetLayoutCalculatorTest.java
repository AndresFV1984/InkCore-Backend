package com.inkcore.domain.paper.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SheetLayoutCalculatorTest {

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private static SheetLayoutCalculator.Result calc(String pw, String ph, String sw, String sh, String trim) {
        return SheetLayoutCalculator.calculate(bd(pw), bd(ph), "cm", bd(sw), bd(sh), trim == null ? null : bd(trim));
    }

    @Test
    void pliego70x100_daDosTamanos50x70() {
        SheetLayoutCalculator.Result result = calc("70", "100", "50", "70", null);
        assertEquals(2, result.sizesPerSheet());
        assertTrue(result.cutRequired());
        assertEquals(0, BigDecimal.ZERO.compareTo(result.wasteRatio()));
    }

    @Test
    void pliego70x100_daCuatroTamanos35x50_enCualquierOrientacionDelTamano() {
        assertEquals(4, calc("70", "100", "35", "50", null).sizesPerSheet());
        assertEquals(4, calc("70", "100", "50", "35", null).sizesPerSheet());
        assertEquals(4, calc("100", "70", "35", "50", null).sizesPerSheet());
    }

    @Test
    void pliego60x90_daUnTamano50x70_conDesperdicio() {
        SheetLayoutCalculator.Result result = calc("60", "90", "50", "70", null);
        assertEquals(1, result.sizesPerSheet());
        // 1 - 3500 / 5400 = 0,3519
        assertEquals(0, bd("0.3519").compareTo(result.wasteRatio()));
    }

    @Test
    void tercioDePliego_33_3x70_daTres() {
        assertEquals(3, calc("70", "100", "33.3", "70", null).sizesPerSheet());
    }

    @Test
    void corteMixto_aprovechaElSobranteGirandoLaPieza() {
        // 50x30 con piezas 20x10: la cuadrícula pura da 6 (2x3) o 5 (5x1).
        // Mixto: 2 columnas de 20 con la pieza derecha (2x3 = 6) + franja de 10x30 con la pieza girada (1) = 7.
        assertEquals(7, calc("50", "30", "20", "10", null).sizesPerSheet());
    }

    @Test
    void refile_puedeReducirLosTamanos() {
        assertEquals(2, calc("70", "100", "50", "70", "0").sizesPerSheet());
        // 70x100 con 0,5 cm por borde -> 69x99: ya no caben dos de 50x70
        assertEquals(1, calc("70", "100", "50", "70", "0.5").sizesPerSheet());
    }

    @Test
    void tamanoIgualAlPliego_noRequiereCorte() {
        SheetLayoutCalculator.Result result = calc("70", "100", "100", "70", "0.5");
        assertEquals(1, result.sizesPerSheet());
        assertFalse(result.cutRequired());
    }

    @Test
    void tamanoMasGrandeQueElPliego_noCabe() {
        SheetLayoutCalculator.Result result = calc("60", "90", "70", "100", null);
        assertEquals(0, result.sizesPerSheet());
        assertFalse(result.fits());
    }

    @Test
    void convierteUnidadesDelPliego() {
        SheetLayoutCalculator.Result mm = SheetLayoutCalculator.calculate(
                bd("700"), bd("1000"), "mm", bd("35"), bd("50"), null);
        assertEquals(4, mm.sizesPerSheet());
    }

    @Test
    void rechazaMedidasInvalidas() {
        assertThrows(IllegalArgumentException.class, () -> calc("0", "100", "35", "50", null));
        assertThrows(IllegalArgumentException.class, () -> calc("70", "100", "35", "0", null));
        assertThrows(IllegalArgumentException.class, () -> calc("70", "100", "35", "50", "-1"));
    }
}
