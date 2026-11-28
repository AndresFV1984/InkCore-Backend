package com.inkcore.domain.cutrate.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Tarifa de corte (catálogo). Aplica a los cortes cuyo número de tamaños por pliego
 * cae dentro de [minSizesPerSheet, maxSizesPerSheet]. El valor se usa igual que el
 * {@code cut_value} del despiece: valor por unidad de empaque.
 */
public final class CutRate {

    private final String cutRateId;
    private final String companyId;
    private final String name;
    private final int minSizesPerSheet;
    private final int maxSizesPerSheet;
    private final BigDecimal cutValue;
    private final boolean state;
    private final LocalDate creationDate;

    private CutRate(
            String cutRateId,
            String companyId,
            String name,
            int minSizesPerSheet,
            int maxSizesPerSheet,
            BigDecimal cutValue,
            boolean state,
            LocalDate creationDate
    ) {
        this.cutRateId = cutRateId;
        this.companyId = companyId;
        this.name = name;
        this.minSizesPerSheet = minSizesPerSheet;
        this.maxSizesPerSheet = maxSizesPerSheet;
        this.cutValue = cutValue;
        this.state = state;
        this.creationDate = creationDate;
    }

    public static CutRate createNew(
            String companyId,
            String name,
            Integer minSizesPerSheet,
            Integer maxSizesPerSheet,
            BigDecimal cutValue,
            boolean state,
            LocalDate creationDate
    ) {
        requireNotBlank(companyId, "La empresa es obligatoria");
        return build(UUID.randomUUID().toString(), companyId.trim(), name, minSizesPerSheet, maxSizesPerSheet,
                cutValue, state, creationDate);
    }

    public CutRate update(
            String name,
            Integer minSizesPerSheet,
            Integer maxSizesPerSheet,
            BigDecimal cutValue,
            boolean state
    ) {
        return build(this.cutRateId, this.companyId, name, minSizesPerSheet, maxSizesPerSheet,
                cutValue, state, this.creationDate);
    }

    public static CutRate reconstitute(
            String cutRateId,
            String companyId,
            String name,
            int minSizesPerSheet,
            int maxSizesPerSheet,
            BigDecimal cutValue,
            boolean state,
            LocalDate creationDate
    ) {
        return new CutRate(cutRateId, companyId, name, minSizesPerSheet, maxSizesPerSheet, cutValue, state,
                creationDate);
    }

    private static CutRate build(
            String cutRateId,
            String companyId,
            String name,
            Integer minSizesPerSheet,
            Integer maxSizesPerSheet,
            BigDecimal cutValue,
            boolean state,
            LocalDate creationDate
    ) {
        requireNotBlank(name, "El nombre es obligatorio");
        if (minSizesPerSheet == null) {
            throw new IllegalArgumentException("El campo \"Tamaños por pliego desde\" es obligatorio");
        }
        if (maxSizesPerSheet == null) {
            throw new IllegalArgumentException("El campo \"Tamaños por pliego hasta\" es obligatorio");
        }
        if (minSizesPerSheet < 1) {
            throw new IllegalArgumentException("\"Tamaños por pliego desde\" debe ser al menos 1");
        }
        if (maxSizesPerSheet < minSizesPerSheet) {
            throw new IllegalArgumentException("\"Tamaños por pliego hasta\" debe ser mayor o igual que \"desde\"");
        }
        if (cutValue == null || cutValue.signum() <= 0) {
            throw new IllegalArgumentException("El valor corte debe ser mayor que 0");
        }
        return new CutRate(
                cutRateId,
                companyId,
                name.trim(),
                minSizesPerSheet,
                maxSizesPerSheet,
                cutValue.setScale(2, RoundingMode.HALF_UP),
                state,
                creationDate
        );
    }

    /** True si el número de tamaños por pliego cae en el rango de esta tarifa. */
    public boolean covers(int sizesPerSheet) {
        return sizesPerSheet >= minSizesPerSheet && sizesPerSheet <= maxSizesPerSheet;
    }

    /** True si los rangos de ambas tarifas comparten al menos un valor. */
    public boolean overlaps(CutRate other) {
        return other != null
                && this.minSizesPerSheet <= other.maxSizesPerSheet
                && other.minSizesPerSheet <= this.maxSizesPerSheet;
    }

    /** Texto del rango para mensajes: "3 a 4" o "2" si desde = hasta. */
    public String rangeLabel() {
        return minSizesPerSheet == maxSizesPerSheet
                ? String.valueOf(minSizesPerSheet)
                : minSizesPerSheet + " a " + maxSizesPerSheet;
    }

    private static void requireNotBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }

    public String getCutRateId() {
        return cutRateId;
    }

    public String getCompanyId() {
        return companyId;
    }

    public String getName() {
        return name;
    }

    public int getMinSizesPerSheet() {
        return minSizesPerSheet;
    }

    public int getMaxSizesPerSheet() {
        return maxSizesPerSheet;
    }

    public BigDecimal getCutValue() {
        return cutValue;
    }

    public boolean isState() {
        return state;
    }

    public LocalDate getCreationDate() {
        return creationDate;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CutRate that)) return false;
        return Objects.equals(cutRateId, that.cutRateId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(cutRateId);
    }
}
