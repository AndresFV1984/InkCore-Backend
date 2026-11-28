package com.inkcore.domain.productionorder.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Medida final de la pieza terminada (mm), sin sangrado. Ancho y alto se guardan tal como se
 * ingresan: nunca se intercambian.
 *
 * <p>Reglas:
 * <ul>
 *   <li>Ambos mayores que 0, con decimales (escala 2).</li>
 *   <li>Si se informa uno, se exige el otro.</li>
 *   <li>Obligatoria en órdenes nuevas.</li>
 *   <li>Una orden antigua sin medida puede seguir guardándose sin ella; una vez definida,
 *       solo se puede cambiar, no borrar.</li>
 * </ul>
 */
public record PieceFinalSize(BigDecimal widthMm, BigDecimal heightMm) {

    private static final int SCALE = 2;

    /**
     * Resuelve la medida a guardar.
     *
     * @param widthMm   ancho recibido (null = no informado)
     * @param heightMm  alto recibido (null = no informado)
     * @param newOrder  true al crear la orden
     * @param current   medida actual de la orden (null si no tiene)
     * @return la medida validada, o null si una orden antigua sigue sin medida
     */
    public static PieceFinalSize resolve(
            BigDecimal widthMm,
            BigDecimal heightMm,
            boolean newOrder,
            PieceFinalSize current
    ) {
        if (widthMm == null && heightMm == null) {
            if (newOrder) {
                throw new IllegalArgumentException("El ancho y el alto final de la pieza son obligatorios");
            }
            if (current != null) {
                throw new IllegalArgumentException(
                        "La medida final de la pieza ya está definida; puede cambiarla pero no borrarla");
            }
            return null;
        }
        if (widthMm == null) {
            throw new IllegalArgumentException("Ingrese el ancho final de la pieza");
        }
        if (heightMm == null) {
            throw new IllegalArgumentException("Ingrese el alto final de la pieza");
        }
        if (widthMm.signum() <= 0) {
            throw new IllegalArgumentException("El ancho final de la pieza debe ser mayor que 0");
        }
        if (heightMm.signum() <= 0) {
            throw new IllegalArgumentException("El alto final de la pieza debe ser mayor que 0");
        }
        return new PieceFinalSize(
                widthMm.setScale(SCALE, RoundingMode.HALF_UP),
                heightMm.setScale(SCALE, RoundingMode.HALF_UP)
        );
    }

    /** Reconstrucción desde base de datos: null si la orden no tiene medida (órdenes antiguas). */
    public static PieceFinalSize ofNullable(BigDecimal widthMm, BigDecimal heightMm) {
        return widthMm == null || heightMm == null ? null : new PieceFinalSize(widthMm, heightMm);
    }
}
