package com.inkcore.domain.companysettings.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Parámetros generales de la aplicación por compañía (pantalla Configuración).
 * Cada parámetro es un campo tipado; si la compañía no configuró nada se usan
 * los valores de {@link #defaults(String)}.
 */
public final class CompanySettings {

    /** Máximo razonable de refile por borde (cm); evita errores de digitación. */
    public static final BigDecimal MAX_CUT_TRIM_MM = new BigDecimal("100");
    /** Producción › Preprensa: valor inicial del sangrado por defecto (mm). */
    public static final BigDecimal DEFAULT_PREPRESS_BLEED_MM = new BigDecimal("3.00");
    public static final BigDecimal MAX_PREPRESS_BLEED_MM = new BigDecimal("20");

    private final String companyId;
    /** Producción › Corte: refile por borde del pliego (cm). */
    private final BigDecimal cutTrimMm;
    /** Producción › Preprensa: sangrado por defecto (mm) que se precarga en nuevos registros de planchas. */
    private final BigDecimal prepressBleedMm;
    private final LocalDateTime updatedAt;

    private CompanySettings(
            String companyId,
            BigDecimal cutTrimMm,
            BigDecimal prepressBleedMm,
            LocalDateTime updatedAt
    ) {
        this.companyId = companyId;
        this.cutTrimMm = cutTrimMm;
        this.prepressBleedMm = prepressBleedMm;
        this.updatedAt = updatedAt;
    }

    public static CompanySettings defaults(String companyId) {
        requireCompany(companyId);
        return new CompanySettings(
                companyId.trim(), BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP), DEFAULT_PREPRESS_BLEED_MM, null);
    }

    public static CompanySettings reconstitute(
            String companyId,
            BigDecimal cutTrimMm,
            BigDecimal prepressBleedMm,
            LocalDateTime updatedAt
    ) {
        return new CompanySettings(
                companyId,
                cutTrimMm == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : cutTrimMm,
                prepressBleedMm == null ? DEFAULT_PREPRESS_BLEED_MM : prepressBleedMm,
                updatedAt
        );
    }

    public CompanySettings update(BigDecimal cutTrimMm, BigDecimal prepressBleedMm, LocalDateTime updatedAt) {
        return new CompanySettings(
                this.companyId, normalizeCutTrim(cutTrimMm), normalizePrepressBleed(prepressBleedMm), updatedAt);
    }

    static BigDecimal normalizePrepressBleed(BigDecimal value) {
        if (value == null) {
            throw new IllegalArgumentException("El sangrado por defecto es obligatorio");
        }
        if (value.signum() < 0) {
            throw new IllegalArgumentException("El sangrado por defecto no puede ser negativo");
        }
        if (value.compareTo(MAX_PREPRESS_BLEED_MM) > 0) {
            throw new IllegalArgumentException(
                    "El sangrado por defecto no puede superar " + MAX_PREPRESS_BLEED_MM.toPlainString() + " mm");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    static BigDecimal normalizeCutTrim(BigDecimal value) {
        if (value == null) {
            throw new IllegalArgumentException("El refile es obligatorio");
        }
        if (value.signum() < 0) {
            throw new IllegalArgumentException("El refile no puede ser negativo");
        }
        if (value.compareTo(MAX_CUT_TRIM_MM) > 0) {
            throw new IllegalArgumentException("El refile no puede superar " + MAX_CUT_TRIM_MM.toPlainString() + " mm por borde");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static void requireCompany(String companyId) {
        if (companyId == null || companyId.isBlank()) {
            throw new IllegalArgumentException("La empresa es obligatoria");
        }
    }

    public String getCompanyId() {
        return companyId;
    }

    public BigDecimal getCutTrimMm() {
        return cutTrimMm;
    }

    public BigDecimal getPrepressBleedMm() {
        return prepressBleedMm;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CompanySettings that)) return false;
        return Objects.equals(companyId, that.companyId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(companyId);
    }
}
