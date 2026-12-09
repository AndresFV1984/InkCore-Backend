package com.inkcore.domain.cutrate.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Tarifa de corte (catálogo): un tramo de cobro.
 * <p>
 * Aplica a los cortes cuyo número de tamaños por pliego cae en [minSizesPerSheet, maxSizesPerSheet],
 * para un tipo de papel ({@code paperTypeId}; {@code null} = "Todos los tipos") y una unidad de
 * empaque ({@code packageUnit}, pliegos). Cada tarifa es un tramo de pliegos
 * [{@code sheetsFrom}, {@code sheetsTo}] ({@code sheetsTo} {@code null} = sin límite) con su valor por
 * empaque ({@code cutValue}). Los tramos del mismo grupo se cobran acumulados.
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
    private final String paperTypeId;
    private final Integer packageUnit;
    private final int sheetsFrom;
    private final Integer sheetsTo;

    private CutRate(
            String cutRateId,
            String companyId,
            String name,
            int minSizesPerSheet,
            int maxSizesPerSheet,
            BigDecimal cutValue,
            boolean state,
            LocalDate creationDate,
            String paperTypeId,
            Integer packageUnit,
            int sheetsFrom,
            Integer sheetsTo
    ) {
        this.cutRateId = cutRateId;
        this.companyId = companyId;
        this.name = name;
        this.minSizesPerSheet = minSizesPerSheet;
        this.maxSizesPerSheet = maxSizesPerSheet;
        this.cutValue = cutValue;
        this.state = state;
        this.creationDate = creationDate;
        this.paperTypeId = paperTypeId;
        this.packageUnit = packageUnit;
        this.sheetsFrom = sheetsFrom;
        this.sheetsTo = sheetsTo;
    }

    /** Datos de tramo: tipo de papel, empaque y pliegos desde/hasta. */
    public record Tier(String paperTypeId, Integer packageUnit, Integer sheetsFrom, Integer sheetsTo) {
        public static final Tier LEGACY = new Tier(null, null, null, null);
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
        return createNew(companyId, name, minSizesPerSheet, maxSizesPerSheet, cutValue, state, creationDate, Tier.LEGACY);
    }

    public static CutRate createNew(
            String companyId,
            String name,
            Integer minSizesPerSheet,
            Integer maxSizesPerSheet,
            BigDecimal cutValue,
            boolean state,
            LocalDate creationDate,
            Tier tier
    ) {
        requireNotBlank(companyId, "La empresa es obligatoria");
        return build(UUID.randomUUID().toString(), companyId.trim(), name, minSizesPerSheet, maxSizesPerSheet,
                cutValue, state, creationDate, tier);
    }

    public CutRate update(
            String name,
            Integer minSizesPerSheet,
            Integer maxSizesPerSheet,
            BigDecimal cutValue,
            boolean state
    ) {
        return update(name, minSizesPerSheet, maxSizesPerSheet, cutValue, state,
                new Tier(paperTypeId, packageUnit, sheetsFrom, sheetsTo));
    }

    public CutRate update(
            String name,
            Integer minSizesPerSheet,
            Integer maxSizesPerSheet,
            BigDecimal cutValue,
            boolean state,
            Tier tier
    ) {
        return build(this.cutRateId, this.companyId, name, minSizesPerSheet, maxSizesPerSheet,
                cutValue, state, this.creationDate, tier);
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
        return reconstitute(cutRateId, companyId, name, minSizesPerSheet, maxSizesPerSheet, cutValue, state,
                creationDate, null, null, null, null);
    }

    public static CutRate reconstitute(
            String cutRateId,
            String companyId,
            String name,
            int minSizesPerSheet,
            int maxSizesPerSheet,
            BigDecimal cutValue,
            boolean state,
            LocalDate creationDate,
            String paperTypeId,
            Integer packageUnit,
            Integer sheetsFrom,
            Integer sheetsTo
    ) {
        return new CutRate(cutRateId, companyId, name, minSizesPerSheet, maxSizesPerSheet, cutValue, state,
                creationDate, blankToNull(paperTypeId), packageUnit,
                sheetsFrom == null || sheetsFrom < 1 ? 1 : sheetsFrom, sheetsTo);
    }

    private static CutRate build(
            String cutRateId,
            String companyId,
            String name,
            Integer minSizesPerSheet,
            Integer maxSizesPerSheet,
            BigDecimal cutValue,
            boolean state,
            LocalDate creationDate,
            Tier tier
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
        Tier t = tier == null ? Tier.LEGACY : tier;
        if (t.packageUnit() != null && t.packageUnit() <= 0) {
            throw new IllegalArgumentException("La unidad de empaque debe ser mayor que 0");
        }
        int from = t.sheetsFrom() == null ? 1 : t.sheetsFrom();
        if (from < 1) {
            throw new IllegalArgumentException("\"Pliegos desde\" debe ser al menos 1");
        }
        if (t.sheetsTo() != null && t.sheetsTo() < from) {
            throw new IllegalArgumentException("\"Pliegos hasta\" debe ser mayor o igual que \"Pliegos desde\"");
        }
        return new CutRate(
                cutRateId,
                companyId,
                name.trim(),
                minSizesPerSheet,
                maxSizesPerSheet,
                cutValue.setScale(2, RoundingMode.HALF_UP),
                state,
                creationDate,
                blankToNull(t.paperTypeId()),
                t.packageUnit(),
                from,
                t.sheetsTo()
        );
    }

    /** True si el número de tamaños por pliego cae en el rango de esta tarifa. */
    public boolean covers(int sizesPerSheet) {
        return sizesPerSheet >= minSizesPerSheet && sizesPerSheet <= maxSizesPerSheet;
    }

    /** Mismo grupo de cobro: mismo tipo de papel (o ambos "Todos") y misma unidad de empaque. */
    public boolean sameGroup(CutRate other) {
        return other != null
                && Objects.equals(paperTypeId, other.paperTypeId)
                && Objects.equals(packageUnit, other.packageUnit);
    }

    public boolean sameSizesRange(CutRate other) {
        return other != null
                && minSizesPerSheet == other.minSizesPerSheet
                && maxSizesPerSheet == other.maxSizesPerSheet;
    }

    private boolean sizesOverlap(CutRate other) {
        return this.minSizesPerSheet <= other.maxSizesPerSheet && other.minSizesPerSheet <= this.maxSizesPerSheet;
    }

    /** True si los tramos de pliegos comparten al menos un pliego. */
    public boolean sheetsOverlap(CutRate other) {
        long thisTo = sheetsTo == null ? Long.MAX_VALUE : sheetsTo;
        long otherTo = other.sheetsTo == null ? Long.MAX_VALUE : other.sheetsTo;
        return this.sheetsFrom <= otherTo && other.sheetsFrom <= thisTo;
    }

    /**
     * Conflicto con otra tarifa del mismo grupo (tipo + empaque):
     * - rangos de tamaños distintos que se cruzan (ambiguo), o
     * - mismo rango de tamaños con tramos de pliegos que se cruzan.
     */
    public boolean overlaps(CutRate other) {
        if (other == null || !sameGroup(other) || !sizesOverlap(other)) {
            return false;
        }
        return !sameSizesRange(other) || sheetsOverlap(other);
    }

    /** Texto del rango para mensajes: "3 a 4" o "2" si desde = hasta. */
    public String rangeLabel() {
        return minSizesPerSheet == maxSizesPerSheet
                ? String.valueOf(minSizesPerSheet)
                : minSizesPerSheet + " a " + maxSizesPerSheet;
    }

    /** Texto del tramo de pliegos: "1 a 500" o "1.001 en adelante". */
    public String sheetsLabel() {
        return sheetsTo == null ? sheetsFrom + " en adelante" : sheetsFrom + " a " + sheetsTo;
    }

    private static void requireNotBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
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

    /** Tipo de papel; {@code null} = "Todos los tipos". */
    public String getPaperTypeId() {
        return paperTypeId;
    }

    public Integer getPackageUnit() {
        return packageUnit;
    }

    public int getSheetsFrom() {
        return sheetsFrom;
    }

    /** {@code null} = sin límite. */
    public Integer getSheetsTo() {
        return sheetsTo;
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
