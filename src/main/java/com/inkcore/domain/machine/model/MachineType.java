package com.inkcore.domain.machine.model;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Tipo de máquina en catálogo.
 * Los valores de fase de OP coinciden con {@code station_operation_events.phase};
 * {@link #IMPRESION_PREAJUSTE} es subetapa de Impresión solo para Preajuste CPC
 * (no se precarga en {@code production_order_machine_usage}).
 */
public enum MachineType {

    PREPRENSA("preprensa"),
    CORTE_PAPEL("corte-papel"),
    IMPRESION("impresion"),
    /** Subetapa de Impresión: perfiles CPC / llaves de tinta. */
    IMPRESION_PREAJUSTE("impresion-preajuste"),
    TERMINADOS("terminados"),
    ACABADOS("acabados");

    private final String apiValue;

    MachineType(String apiValue) {
        this.apiValue = apiValue;
    }

    public String getApiValue() {
        return apiValue;
    }

    /** True si alimenta machine_usage / costeo de etapas de la OP. */
    public boolean isOrderPhase() {
        return this != IMPRESION_PREAJUSTE;
    }

    /**
     * True para las máquinas de impresión ({@link #IMPRESION} e {@link #IMPRESION_PREAJUSTE}):
     * admiten especificaciones de impresión (límites de hoja) y se pueden elegir en Preprensa.
     */
    public boolean isPrinting() {
        return this == IMPRESION || this == IMPRESION_PREAJUSTE;
    }

    /**
     * Valores de {@code machine_type} que comparten la misma máquina preferida: {@link #IMPRESION} e
     * {@link #IMPRESION_PREAJUSTE} cuentan como un solo tipo; el resto es único por sí mismo.
     */
    public List<String> preferredGroupApiValues() {
        return isPrinting()
                ? List.of(IMPRESION.apiValue, IMPRESION_PREAJUSTE.apiValue)
                : List.of(apiValue);
    }

    /** True si ambos tipos comparten la misma máquina preferida. */
    public boolean sharesPreferredWith(MachineType other) {
        return other != null && preferredGroupApiValues().contains(other.apiValue);
    }

    public static MachineType fromApiValue(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("El tipo de máquina es obligatorio");
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(type -> type.apiValue.equals(normalized))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "El tipo de máquina debe ser preprensa, corte-papel, impresion, "
                                + "impresion-preajuste, terminados o acabados"));
    }
}
