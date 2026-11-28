package com.inkcore.domain.paper.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * Calcula cuántos tamaños (hoja que entra a la máquina) salen de un pliego con cortes de guillotina.
 *
 * <p>Evalúa las dos orientaciones puras y los cortes mixtos en dos etapas: el pliego se divide
 * en dos bloques (a lo ancho o a lo alto) y cada bloque se llena con una orientación. Es el
 * patrón habitual de guillotina y cubre casos como 70×100 → 35×50 (4) o 70×100 → 50×70 (2).
 *
 * <p>El refile se descuenta de cada borde del pliego antes de dividirlo. Si el tamaño coincide
 * exactamente con el pliego, no hay corte ({@link Result#cutRequired()} = false).
 *
 * <p>Las medidas se manejan en centésimas de cm (enteros) para evitar errores de redondeo.
 */
public final class SheetLayoutCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal MM_PER_CM = BigDecimal.TEN;
    private static final BigDecimal CM_PER_INCH = new BigDecimal("2.54");

    private SheetLayoutCalculator() {
    }

    /**
     * @param sizesPerSheet tamaños que salen de un pliego (0 si el tamaño no cabe)
     * @param cutRequired   false si el tamaño es el mismo pliego (no hay que cortar)
     * @param wasteRatio    fracción del área del pliego completo que no se aprovecha (0..1)
     */
    public record Result(int sizesPerSheet, boolean cutRequired, BigDecimal wasteRatio) {

        public boolean fits() {
            return sizesPerSheet > 0;
        }
    }

    /**
     * @param paperWidth  ancho del pliego
     * @param paperHeight alto del pliego
     * @param paperUnit   unidad del pliego: cm, mm o in
     * @param sheetWidthCm  ancho del tamaño hoja (cm)
     * @param sheetHeightCm alto del tamaño hoja (cm)
     * @param trimCm      refile por borde (cm); null = 0
     */
    public static Result calculate(
            BigDecimal paperWidth,
            BigDecimal paperHeight,
            String paperUnit,
            BigDecimal sheetWidthCm,
            BigDecimal sheetHeightCm,
            BigDecimal trimCm
    ) {
        requirePositive(paperWidth, "El ancho del pliego debe ser mayor que 0");
        requirePositive(paperHeight, "El alto del pliego debe ser mayor que 0");
        requirePositive(sheetWidthCm, "El ancho del tamaño hoja debe ser mayor que 0");
        requirePositive(sheetHeightCm, "El alto del tamaño hoja debe ser mayor que 0");
        BigDecimal trim = trimCm == null ? BigDecimal.ZERO : trimCm;
        if (trim.signum() < 0) {
            throw new IllegalArgumentException("El refile no puede ser negativo");
        }

        long paperW = toHundredths(toCm(paperWidth, paperUnit));
        long paperH = toHundredths(toCm(paperHeight, paperUnit));
        long sheetW = toHundredths(sheetWidthCm);
        long sheetH = toHundredths(sheetHeightCm);

        if (sameSize(paperW, paperH, sheetW, sheetH)) {
            return new Result(1, false, BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP));
        }

        long trimTotal = 2 * toHundredths(trim);
        long usableW = paperW - trimTotal;
        long usableH = paperH - trimTotal;
        int count = usableW > 0 && usableH > 0 ? maxPieces(usableW, usableH, sheetW, sheetH) : 0;

        return new Result(count, true, wasteRatio(count, paperW, paperH, sheetW, sheetH));
    }

    /** Máximo de piezas w×h (rotables) en un rectángulo W×H con guillotina de dos etapas. */
    static int maxPieces(long width, long height, long pieceW, long pieceH) {
        int best = Math.max(grid(width, height, pieceW, pieceH), grid(width, height, pieceH, pieceW));
        best = Math.max(best, mixedSplit(width, height, pieceW, pieceH));
        best = Math.max(best, mixedSplit(width, height, pieceH, pieceW));
        // Mismo análisis dividiendo a lo alto (equivale a girar el pliego).
        best = Math.max(best, mixedSplit(height, width, pieceW, pieceH));
        best = Math.max(best, mixedSplit(height, width, pieceH, pieceW));
        return best;
    }

    /** Divide el ancho: i columnas con la pieza en (a×b) y el resto con la pieza girada (b×a). */
    private static int mixedSplit(long width, long height, long a, long b) {
        int best = 0;
        long columns = width / a;
        for (long i = 0; i <= columns; i++) {
            long firstBlock = i * (height / b);
            long remainingWidth = width - i * a;
            long secondBlock = grid(remainingWidth, height, b, a);
            best = (int) Math.max(best, firstBlock + secondBlock);
        }
        return best;
    }

    private static int grid(long width, long height, long pieceW, long pieceH) {
        if (width <= 0 || height <= 0 || pieceW <= 0 || pieceH <= 0) {
            return 0;
        }
        return (int) ((width / pieceW) * (height / pieceH));
    }

    private static boolean sameSize(long paperW, long paperH, long sheetW, long sheetH) {
        return (paperW == sheetW && paperH == sheetH) || (paperW == sheetH && paperH == sheetW);
    }

    private static BigDecimal wasteRatio(int count, long paperW, long paperH, long sheetW, long sheetH) {
        BigDecimal paperArea = BigDecimal.valueOf(paperW).multiply(BigDecimal.valueOf(paperH));
        if (paperArea.signum() <= 0 || count <= 0) {
            return BigDecimal.ONE.setScale(4, RoundingMode.HALF_UP);
        }
        BigDecimal used = BigDecimal.valueOf(count)
                .multiply(BigDecimal.valueOf(sheetW))
                .multiply(BigDecimal.valueOf(sheetH));
        BigDecimal ratio = BigDecimal.ONE.subtract(used.divide(paperArea, 6, RoundingMode.HALF_UP));
        return ratio.max(BigDecimal.ZERO).setScale(4, RoundingMode.HALF_UP);
    }

    /** Convierte una medida del catálogo de papeles a cm. */
    public static BigDecimal toCm(BigDecimal value, String unit) {
        String u = unit == null ? "cm" : unit.trim().toLowerCase(Locale.ROOT);
        return switch (u) {
            case "mm" -> value.divide(MM_PER_CM, 4, RoundingMode.HALF_UP);
            case "in" -> value.multiply(CM_PER_INCH);
            case "cm", "" -> value;
            default -> throw new IllegalArgumentException("Unidad de medida no soportada: " + unit);
        };
    }

    private static long toHundredths(BigDecimal cm) {
        return cm.multiply(HUNDRED).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }

    private static void requirePositive(BigDecimal value, String message) {
        if (value == null || value.signum() <= 0) {
            throw new IllegalArgumentException(message);
        }
    }
}
