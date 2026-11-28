package com.inkcore.domain.papertype.model;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Tipo de papel del catálogo (ej. BOND, PROPALCOTE). Agrupa los registros de Papel que son el
 * mismo material con distinto gramaje o formato. El nombre es único por compañía sin distinguir
 * mayúsculas ni espacios al inicio o al final.
 */
public final class PaperType {

    public static final int MAX_NAME_LENGTH = 80;

    private final String paperTypeId;
    private final String companyId;
    private final String name;
    private final boolean state;
    private final LocalDate creationDate;

    private PaperType(String paperTypeId, String companyId, String name, boolean state, LocalDate creationDate) {
        this.paperTypeId = paperTypeId;
        this.companyId = companyId;
        this.name = name;
        this.state = state;
        this.creationDate = creationDate;
    }

    public static PaperType createNew(String companyId, String name, boolean state, LocalDate creationDate) {
        if (companyId == null || companyId.isBlank()) {
            throw new IllegalArgumentException("La empresa es obligatoria");
        }
        return new PaperType(UUID.randomUUID().toString(), companyId.trim(), normalizeName(name), state, creationDate);
    }

    public PaperType update(String name, boolean state) {
        return new PaperType(paperTypeId, companyId, normalizeName(name), state, creationDate);
    }

    public static PaperType reconstitute(
            String paperTypeId,
            String companyId,
            String name,
            boolean state,
            LocalDate creationDate
    ) {
        return new PaperType(paperTypeId, companyId, name, state, creationDate);
    }

    /** Nombre sin espacios al inicio o al final; obligatorio. */
    public static String normalizeName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("El nombre del tipo de papel es obligatorio");
        }
        String trimmed = name.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException(
                    "El nombre del tipo de papel no puede superar " + MAX_NAME_LENGTH + " caracteres");
        }
        return trimmed;
    }

    /** Clave de unicidad: sin mayúsculas y sin espacios al inicio o al final. */
    public static String uniqueKey(String name) {
        return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
    }

    public String getPaperTypeId() {
        return paperTypeId;
    }

    public String getCompanyId() {
        return companyId;
    }

    public String getName() {
        return name;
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
        if (!(o instanceof PaperType that)) return false;
        return Objects.equals(paperTypeId, that.paperTypeId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(paperTypeId);
    }
}
