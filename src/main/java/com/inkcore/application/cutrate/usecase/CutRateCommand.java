package com.inkcore.application.cutrate.usecase;

import java.math.BigDecimal;

/** Datos del formulario de Tarifa de corte (alta y edición). */
public record CutRateCommand(
        String name,
        Integer minSizesPerSheet,
        Integer maxSizesPerSheet,
        BigDecimal cutValue,
        Boolean state
) {
}
