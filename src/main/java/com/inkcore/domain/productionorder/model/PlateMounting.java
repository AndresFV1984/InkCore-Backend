package com.inkcore.domain.productionorder.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Datos del asistente de montaje guardados en un registro de planchas (Preprensa).
 * <p>
 * Solo se guardan cuando el diseñador aplica una sugerencia del asistente; en los demás registros
 * (incluidos los antiguos) el montaje es {@code null}. Las referencias a catálogo ({@code paperTypeId},
 * {@code suggestedPaperId}) se validan en el caso de uso.
 *
 * @param mountWidthMm     ancho a montar (mm), sin sangrado
 * @param mountHeightMm    alto a montar (mm), sin sangrado
 * @param bleedMm          sangrado por lado (mm)
 * @param pieceGapMm       separación entre piezas (mm)
 * @param paperTypeId      tipo de papel elegido (FK a paper_types)
 * @param paperGrammage    gramaje elegido
 * @param coatedFilter     filtro de esmaltado usado al sugerir
 * @param suggestedPaperId papel sugerido (FK a papers)
 */
public record PlateMounting(
        BigDecimal mountWidthMm,
        BigDecimal mountHeightMm,
        BigDecimal bleedMm,
        BigDecimal pieceGapMm,
        String paperTypeId,
        BigDecimal paperGrammage,
        CoatedFilter coatedFilter,
        String suggestedPaperId
) {

    /** Filtro opcional «Esmaltado» del asistente. */
    public enum CoatedFilter {
        ALL, YES, NO;

        /** {@code null}/vacío → {@link #ALL}; valor desconocido → {@code null} (lo reporta {@link #violations}). */
        public static CoatedFilter parse(String raw) {
            if (raw == null || raw.isBlank()) {
                return ALL;
            }
            try {
                return valueOf(raw.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                return null;
            }
        }
    }

    /** {@code true} si no trae ningún dato (equivale a no haber usado el asistente). */
    public boolean isEmpty() {
        return mountWidthMm == null && mountHeightMm == null && bleedMm == null && pieceGapMm == null
                && blank(paperTypeId) && paperGrammage == null && blank(suggestedPaperId);
    }

    /** Reglas de valores (sin catálogo). {@code prefix} se antepone a cada mensaje, p. ej. {@code plates[0].mounting}. */
    public List<String> violations(String prefix) {
        List<String> errors = new ArrayList<>();
        if ((mountWidthMm == null) != (mountHeightMm == null)) {
            errors.add(prefix + ".mountSize: indique ancho y alto a montar, o ninguno");
        }
        requirePositive(mountWidthMm, prefix + ".mountWidthMm", errors);
        requirePositive(mountHeightMm, prefix + ".mountHeightMm", errors);
        requireNonNegative(bleedMm, prefix + ".bleedMm", errors);
        requireNonNegative(pieceGapMm, prefix + ".pieceGapMm", errors);
        requirePositive(paperGrammage, prefix + ".paperGrammage", errors);
        if (coatedFilter == null) {
            errors.add(prefix + ".coatedFilter: valores permitidos ALL, YES o NO");
        }
        return errors;
    }

    private static void requirePositive(BigDecimal value, String field, List<String> errors) {
        if (value != null && value.signum() <= 0) {
            errors.add(field + ": debe ser mayor que 0");
        }
    }

    private static void requireNonNegative(BigDecimal value, String field, List<String> errors) {
        if (value != null && value.signum() < 0) {
            errors.add(field + ": debe ser mayor o igual que 0");
        }
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
