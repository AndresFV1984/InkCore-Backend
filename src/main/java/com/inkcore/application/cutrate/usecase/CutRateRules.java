package com.inkcore.application.cutrate.usecase;

import com.inkcore.domain.cutrate.exception.CutRateConflictException;
import com.inkcore.domain.cutrate.model.CutRate;
import com.inkcore.domain.cutrate.model.CutRateTable;
import com.inkcore.domain.cutrate.ports.out.CutRateRepositoryPort;
import org.springframework.stereotype.Component;

/** Reglas de unicidad compartidas por el alta y la edición de tarifas de corte. */
@Component
class CutRateRules {

    private final CutRateRepositoryPort repository;

    CutRateRules(CutRateRepositoryPort repository) {
        this.repository = repository;
    }

    void requireUnique(CutRate candidate) {
        if (repository.existsByCompanyIdAndNameIgnoreCase(
                candidate.getCompanyId(), candidate.getName(), candidate.getCutRateId())) {
            throw CutRateConflictException.duplicateName(candidate.getName());
        }
        CutRateTable.of(repository.findAllByCompanyId(candidate.getCompanyId()))
                .findOverlapWith(candidate)
                .ifPresent(other -> {
                    throw CutRateConflictException.overlappingRange(
                            candidate.rangeLabel(), other.getName(), other.rangeLabel());
                });
    }
}
