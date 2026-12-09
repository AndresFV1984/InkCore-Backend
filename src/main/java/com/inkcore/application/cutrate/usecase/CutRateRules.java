package com.inkcore.application.cutrate.usecase;

import com.inkcore.domain.cutrate.exception.CutRateConflictException;
import com.inkcore.domain.cutrate.model.CutRate;
import com.inkcore.domain.cutrate.model.CutRateTable;
import com.inkcore.domain.cutrate.ports.out.CutRateRepositoryPort;
import com.inkcore.domain.cutrate.ports.out.CutRateSourcesPort;
import com.inkcore.domain.papertype.model.PaperType;
import com.inkcore.domain.papertype.ports.out.PaperTypeRepositoryPort;
import org.springframework.stereotype.Component;

import java.util.Objects;

/** Reglas compartidas por el alta y la edición de tarifas de corte. */
@Component
class CutRateRules {

    private final CutRateRepositoryPort repository;
    private final PaperTypeRepositoryPort paperTypeRepository;
    private final CutRateSourcesPort sources;

    CutRateRules(CutRateRepositoryPort repository, PaperTypeRepositoryPort paperTypeRepository, CutRateSourcesPort sources) {
        this.repository = repository;
        this.paperTypeRepository = paperTypeRepository;
        this.sources = sources;
    }

    /**
     * Tipo de papel y empaque deben existir en sus fuentes (Tipos de papel activos y empaques de
     * Precios papel). Solo se exige si cambian: una tarifa cuyo tipo o empaque dejó de existir se
     * conserva y se puede seguir editando (queda marcada con aviso).
     */
    void requireValidSources(CutRate candidate, CutRate previous) {
        if (candidate.getPackageUnit() == null) {
            throw CutRateConflictException.invalidSource("La unidad de empaque es obligatoria");
        }
        String typeId = candidate.getPaperTypeId();
        boolean typeChanged = previous == null || !Objects.equals(typeId, previous.getPaperTypeId());
        if (typeId != null && typeChanged) {
            PaperType type = paperTypeRepository.findById(typeId)
                    .filter(t -> candidate.getCompanyId().equals(t.getCompanyId()))
                    .orElseThrow(() -> CutRateConflictException.invalidSource("El tipo de papel no existe en Tipos de papel"));
            if (!type.isState()) {
                throw CutRateConflictException.invalidSource("El tipo de papel \"" + type.getName() + "\" está inactivo");
            }
        }
        boolean unitChanged = previous == null || !Objects.equals(candidate.getPackageUnit(), previous.getPackageUnit());
        if (!unitChanged && !typeChanged) {
            return;
        }
        // Solo empaques registrados en Precios papel; con tipo, los de los papeles de ese tipo.
        java.util.List<Integer> allowed = typeId == null
                ? sources.activePackageUnits(candidate.getCompanyId())
                : sources.activePackageUnitsByPaperType(candidate.getCompanyId()).getOrDefault(typeId, java.util.List.of());
        if (!allowed.contains(candidate.getPackageUnit())) {
            throw CutRateConflictException.invalidSource("La unidad de empaque " + candidate.getPackageUnit()
                    + (typeId == null
                    ? " no existe en los precios de proveedor activos (Precios papel)"
                    : " no está registrada en Precios papel para papeles de este tipo"));
        }
    }

    /** Nombre único y sin cruces frente a las tarifas fuera del grupo que se está guardando. */
    void requireUniqueAmong(CutRate candidate, java.util.List<CutRate> others) {
        boolean duplicate = others.stream()
                .anyMatch(other -> other.getName().trim().equalsIgnoreCase(candidate.getName().trim()));
        if (duplicate) {
            throw CutRateConflictException.duplicateName(candidate.getName());
        }
        CutRateTable.of(others).findOverlapWith(candidate).ifPresent(other -> {
            if (candidate.sameSizesRange(other)) {
                throw CutRateConflictException.overlappingTier(candidate.sheetsLabel(), other.getName(), other.sheetsLabel());
            }
            throw CutRateConflictException.overlappingRange(candidate.rangeLabel(), other.getName(), other.rangeLabel());
        });
    }

    void requireUnique(CutRate candidate) {
        if (repository.existsByCompanyIdAndNameIgnoreCase(
                candidate.getCompanyId(), candidate.getName(), candidate.getCutRateId())) {
            throw CutRateConflictException.duplicateName(candidate.getName());
        }
        CutRateTable.of(repository.findAllByCompanyId(candidate.getCompanyId()))
                .findOverlapWith(candidate)
                .ifPresent(other -> {
                    if (candidate.sameSizesRange(other)) {
                        throw CutRateConflictException.overlappingTier(
                                candidate.sheetsLabel(), other.getName(), other.sheetsLabel());
                    }
                    throw CutRateConflictException.overlappingRange(
                            candidate.rangeLabel(), other.getName(), other.rangeLabel());
                });
    }
}
