package com.inkcore.application.cutrate.usecase;

import java.math.BigDecimal;

/**
 * Datos del formulario de Tarifa de corte (alta y edición).
 *
 * @param paperTypeId null = "Todos los tipos"
 * @param packageUnit unidad de empaque (pliegos); obligatoria
 * @param sheetsFrom  null = 1
 * @param sheetsTo    null = sin límite
 */
public record CutRateCommand(
        String name,
        Integer minSizesPerSheet,
        Integer maxSizesPerSheet,
        BigDecimal cutValue,
        Boolean state,
        String paperTypeId,
        Integer packageUnit,
        Integer sheetsFrom,
        Integer sheetsTo
) {
    /** Compatibilidad: tarifa sin datos de tramo. */
    public CutRateCommand(String name, Integer minSizesPerSheet, Integer maxSizesPerSheet, BigDecimal cutValue, Boolean state) {
        this(name, minSizesPerSheet, maxSizesPerSheet, cutValue, state, null, null, null, null);
    }
}
