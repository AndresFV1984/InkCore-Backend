package com.inkcore.domain.printingrate.model;

/** Tipo de tinta de una tarifa por millar de Impresión. */
public enum PrintingInkType {
    /** Color básico: la plancha no lleva tintas Pantone. */
    BASIC,
    /** Pantone: la plancha lleva al menos una tinta Pantone. */
    PANTONE;

    public static PrintingInkType fromValue(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        for (PrintingInkType type : values()) {
            if (type.name().equalsIgnoreCase(value.trim())) {
                return type;
            }
        }
        throw new IllegalArgumentException("Tipo de tinta inválido: " + value);
    }
}
