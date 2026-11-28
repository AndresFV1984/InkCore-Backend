package com.inkcore.domain.productionorder.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PieceFinalSizeTest {

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private static ProductionOrder legacyOrder() {
        // Orden antigua: sin medida final.
        return ProductionOrder.createNew("company-1", "OP-1", "client-1", "Brochure", null, null, 1000,
                null, null, "user-1", LocalDateTime.of(2026, 11, 28, 10, 0));
    }

    @Test
    void obligatoriaEnOrdenesNuevas() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> PieceFinalSize.resolve(null, null, true, null));
        assertTrue(ex.getMessage().contains("obligatorios"));
    }

    @Test
    void admiteDecimalesYNoIntercambiaAnchoYAlto() {
        PieceFinalSize size = PieceFinalSize.resolve(bd("280"), bd("215.5"), true, null);
        assertEquals(bd("280.00"), size.widthMm(), "el ancho queda como ancho aunque sea el lado mayor");
        assertEquals(bd("215.50"), size.heightMm());
    }

    @Test
    void siSeIngresaUnoExigeElOtro() {
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> PieceFinalSize.resolve(bd("100"), null, false, null)).getMessage().contains("alto"));
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> PieceFinalSize.resolve(null, bd("100"), false, null)).getMessage().contains("ancho"));
    }

    @Test
    void debenSerMayoresQueCero() {
        assertThrows(IllegalArgumentException.class, () -> PieceFinalSize.resolve(bd("0"), bd("10"), true, null));
        assertThrows(IllegalArgumentException.class, () -> PieceFinalSize.resolve(bd("10"), bd("-1"), true, null));
    }

    @Test
    void ordenAntiguaSinMedidaSigueGuardando() {
        ProductionOrder order = legacyOrder();
        order.applyFinalPieceSize(null, null, false);
        assertNull(order.getFinalWidthMm());
        assertNull(order.getFinalHeightMm());
    }

    @Test
    void unaVezDefinidaSoloSePuedeCambiarNoBorrar() {
        ProductionOrder order = legacyOrder();
        order.applyFinalPieceSize(bd("215.5"), bd("280"), false);
        assertEquals(bd("215.50"), order.getFinalWidthMm());

        order.applyFinalPieceSize(bd("100"), bd("150"), false);
        assertEquals(bd("100.00"), order.getFinalWidthMm());
        assertEquals(bd("150.00"), order.getFinalHeightMm());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> order.applyFinalPieceSize(null, null, false));
        assertTrue(ex.getMessage().contains("no borrarla"));
        assertEquals(bd("100.00"), order.getFinalWidthMm(), "la medida no cambia si se rechaza");
    }
}
