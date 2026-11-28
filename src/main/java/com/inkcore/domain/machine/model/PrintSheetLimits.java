package com.inkcore.domain.machine.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Límites de hoja de una máquina de impresión, en milímetros.
 * <p>
 * Reglas:
 * <ul>
 *   <li>Todo valor informado debe ser mayor que 0.</li>
 *   <li>Ancho y alto de cada límite (máximo o mínimo) se informan juntos o ninguno.</li>
 *   <li>La hoja mínima no puede superar la máxima (lado menor con lado menor y lado mayor con lado mayor).</li>
 *   <li>Pinza, margen lateral y margen de cola son opcionales y ≥ 0; {@code null} = sin configurar (distinto de 0).</li>
 *   <li>Con hoja máxima: pinza + cola &lt; lado menor y 2 × lateral &lt; lado mayor (vacíos cuentan como 0).</li>
 * </ul>
 * Cada límite es opcional: solo se valida contra los límites configurados.
 */
public record PrintSheetLimits(
        BigDecimal maxWidthMm,
        BigDecimal maxHeightMm,
        BigDecimal minWidthMm,
        BigDecimal minHeightMm,
        /** Pinza: franja de un borde largo por donde la máquina toma el papel (mm). */
        BigDecimal gripperMarginMm,
        /** Franja sin imprimir a cada lado (mm). */
        BigDecimal sideMarginMm,
        /** Franja sin imprimir en el borde opuesto a la pinza (mm). */
        BigDecimal tailMarginMm
) {

    private static final BigDecimal CM_TO_MM = BigDecimal.TEN;
    private static final int SCALE = 2;

    /** Sin límites configurados (máquinas existentes o que no son de impresión). */
    public static final PrintSheetLimits NONE = new PrintSheetLimits(null, null, null, null);

    /** Solo hoja máxima y mínima (sin márgenes configurados). */
    public PrintSheetLimits(
            BigDecimal maxWidthMm,
            BigDecimal maxHeightMm,
            BigDecimal minWidthMm,
            BigDecimal minHeightMm
    ) {
        this(maxWidthMm, maxHeightMm, minWidthMm, minHeightMm, null, null, null);
    }

    /** Valida y normaliza (escala 2) los límites de hoja, sin márgenes. */
    public static PrintSheetLimits of(
            BigDecimal maxWidthMm,
            BigDecimal maxHeightMm,
            BigDecimal minWidthMm,
            BigDecimal minHeightMm
    ) {
        return of(maxWidthMm, maxHeightMm, minWidthMm, minHeightMm, null, null, null);
    }

    /** Valida y normaliza (escala 2) los límites y márgenes recibidos de la API. */
    public static PrintSheetLimits of(
            BigDecimal maxWidthMm,
            BigDecimal maxHeightMm,
            BigDecimal minWidthMm,
            BigDecimal minHeightMm,
            BigDecimal gripperMarginMm,
            BigDecimal sideMarginMm,
            BigDecimal tailMarginMm
    ) {
        requirePositiveIfPresent(maxWidthMm, "El ancho de la hoja máxima debe ser mayor que 0");
        requirePositiveIfPresent(maxHeightMm, "El alto de la hoja máxima debe ser mayor que 0");
        requirePositiveIfPresent(minWidthMm, "El ancho de la hoja mínima debe ser mayor que 0");
        requirePositiveIfPresent(minHeightMm, "El alto de la hoja mínima debe ser mayor que 0");
        requireNonNegativeIfPresent(gripperMarginMm, "La pinza no puede ser negativa");
        requireNonNegativeIfPresent(sideMarginMm, "El margen lateral no puede ser negativo");
        requireNonNegativeIfPresent(tailMarginMm, "El margen de cola no puede ser negativo");
        if ((maxWidthMm == null) != (maxHeightMm == null)) {
            throw new IllegalArgumentException("La hoja máxima requiere ancho y alto");
        }
        if ((minWidthMm == null) != (minHeightMm == null)) {
            throw new IllegalArgumentException("La hoja mínima requiere ancho y alto");
        }
        PrintSheetLimits limits = new PrintSheetLimits(
                normalize(maxWidthMm), normalize(maxHeightMm),
                normalize(minWidthMm), normalize(minHeightMm),
                normalize(gripperMarginMm), normalize(sideMarginMm), normalize(tailMarginMm)
        );
        if (limits.hasMax() && limits.hasMin()) {
            if (limits.minShortMm().compareTo(limits.maxShortMm()) > 0
                    || limits.minLongMm().compareTo(limits.maxLongMm()) > 0) {
                throw new IllegalArgumentException("La hoja mínima no puede superar la hoja máxima");
            }
        }
        if (limits.hasMax()) {
            BigDecimal gripperPlusTail = zeroIfNull(limits.gripperMarginMm()).add(zeroIfNull(limits.tailMarginMm()));
            if (gripperPlusTail.compareTo(limits.maxShortMm()) >= 0) {
                throw new IllegalArgumentException("La pinza más el margen de cola ("
                        + format(gripperPlusTail) + " mm) debe ser menor que el lado menor de la hoja máxima ("
                        + format(limits.maxShortMm()) + " mm)");
            }
            BigDecimal bothSides = zeroIfNull(limits.sideMarginMm()).multiply(BigDecimal.valueOf(2));
            if (bothSides.compareTo(limits.maxLongMm()) >= 0) {
                throw new IllegalArgumentException("Dos veces el margen lateral ("
                        + format(bothSides) + " mm) debe ser menor que el lado mayor de la hoja máxima ("
                        + format(limits.maxLongMm()) + " mm)");
            }
        }
        return limits;
    }

    public boolean hasMax() {
        return maxWidthMm != null && maxHeightMm != null;
    }

    public boolean hasMin() {
        return minWidthMm != null && minHeightMm != null;
    }

    public boolean isEmpty() {
        return !hasMax() && !hasMin();
    }

    /**
     * Compara un tamaño de hoja (cm) contra los límites configurados: lado menor con lado menor
     * y lado mayor con lado mayor. Devuelve un mensaje por cada límite incumplido (vacío si cumple
     * o si no hay medidas / límites que validar).
     */
    public List<String> violations(BigDecimal sheetWidthCm, BigDecimal sheetHeightCm) {
        List<String> messages = new ArrayList<>();
        if (isEmpty()
                || sheetWidthCm == null || sheetHeightCm == null
                || sheetWidthCm.signum() <= 0 || sheetHeightCm.signum() <= 0) {
            return messages;
        }
        BigDecimal widthMm = sheetWidthCm.multiply(CM_TO_MM);
        BigDecimal heightMm = sheetHeightCm.multiply(CM_TO_MM);
        BigDecimal shortMm = widthMm.min(heightMm);
        BigDecimal longMm = widthMm.max(heightMm);
        String size = format(widthMm) + " × " + format(heightMm) + " mm";
        if (hasMax() && (shortMm.compareTo(maxShortMm()) > 0 || longMm.compareTo(maxLongMm()) > 0)) {
            messages.add("El tamaño hoja " + size + " supera la hoja máxima de "
                    + format(maxWidthMm) + " × " + format(maxHeightMm) + " mm");
        }
        if (hasMin() && (shortMm.compareTo(minShortMm()) < 0 || longMm.compareTo(minLongMm()) < 0)) {
            messages.add("El tamaño hoja " + size + " es menor que la hoja mínima de "
                    + format(minWidthMm) + " × " + format(minHeightMm) + " mm");
        }
        return messages;
    }

    private BigDecimal maxShortMm() {
        return maxWidthMm.min(maxHeightMm);
    }

    private BigDecimal maxLongMm() {
        return maxWidthMm.max(maxHeightMm);
    }

    private BigDecimal minShortMm() {
        return minWidthMm.min(minHeightMm);
    }

    private BigDecimal minLongMm() {
        return minWidthMm.max(minHeightMm);
    }

    private static void requirePositiveIfPresent(BigDecimal value, String message) {
        if (value != null && value.signum() <= 0) {
            throw new IllegalArgumentException(message);
        }
    }

    private static void requireNonNegativeIfPresent(BigDecimal value, String message) {
        if (value != null && value.signum() < 0) {
            throw new IllegalArgumentException(message);
        }
    }

    private static BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static BigDecimal normalize(BigDecimal value) {
        return value == null ? null : value.setScale(SCALE, RoundingMode.HALF_UP);
    }

    private static String format(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
