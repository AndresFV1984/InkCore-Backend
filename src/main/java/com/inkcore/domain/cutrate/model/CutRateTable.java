package com.inkcore.domain.cutrate.model;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Reglas sobre el conjunto de tarifas de corte de una compañía:
 * los rangos activos no se cruzan y cada número de tamaños por pliego
 * resuelve como máximo a una tarifa activa.
 */
public final class CutRateTable {

    private final List<CutRate> rates;

    private CutRateTable(List<CutRate> rates) {
        this.rates = rates.stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingInt(CutRate::getMinSizesPerSheet))
                .toList();
    }

    public static CutRateTable of(List<CutRate> rates) {
        return new CutRateTable(rates == null ? List.of() : rates);
    }

    /** Tarifa activa cuyo rango contiene {@code sizesPerSheet}. */
    public Optional<CutRate> findActiveFor(int sizesPerSheet) {
        if (sizesPerSheet <= 0) {
            return Optional.empty();
        }
        return rates.stream()
                .filter(CutRate::isState)
                .filter(rate -> rate.covers(sizesPerSheet))
                .findFirst();
    }

    /**
     * Primera tarifa activa (distinta del candidato) cuyo rango se cruza con el del candidato.
     * Si el candidato está inactivo no hay conflicto.
     */
    public Optional<CutRate> findOverlapWith(CutRate candidate) {
        if (candidate == null || !candidate.isState()) {
            return Optional.empty();
        }
        return rates.stream()
                .filter(CutRate::isState)
                .filter(rate -> !Objects.equals(rate.getCutRateId(), candidate.getCutRateId()))
                .filter(candidate::overlaps)
                .findFirst();
    }

    public List<CutRate> rates() {
        return rates;
    }
}
