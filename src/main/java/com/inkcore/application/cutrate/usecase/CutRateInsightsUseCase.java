package com.inkcore.application.cutrate.usecase;

import com.inkcore.application.shared.AuthenticatedCompanyResolver;
import com.inkcore.domain.cutrate.model.CutRate;
import com.inkcore.domain.cutrate.ports.out.CutRateRepositoryPort;
import com.inkcore.domain.cutrate.ports.out.CutRateSourcesPort;
import com.inkcore.domain.cutrate.service.CutChargeCalculator;
import com.inkcore.domain.papertype.model.PaperType;
import com.inkcore.domain.papertype.ports.out.PaperTypeRepositoryPort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Tarifas de corte: fuentes para el formulario (tipos de papel y empaques), avisos por tarifa
 * (tipo/empaque inexistente, tramos incompletos) y "Probar tarifa" con el mismo cálculo del corte.
 */
@Service
public class CutRateInsightsUseCase {

    private final CutRateRepositoryPort repository;
    private final PaperTypeRepositoryPort paperTypeRepository;
    private final CutRateSourcesPort sources;
    private final AuthenticatedCompanyResolver companyResolver;

    public CutRateInsightsUseCase(
            CutRateRepositoryPort repository,
            PaperTypeRepositoryPort paperTypeRepository,
            CutRateSourcesPort sources,
            AuthenticatedCompanyResolver companyResolver
    ) {
        this.repository = repository;
        this.paperTypeRepository = paperTypeRepository;
        this.sources = sources;
        this.companyResolver = companyResolver;
    }

    /** packageUnitsByType: empaques de Precios papel de los papeles de cada tipo (paperTypeId → empaques). */
    public record Options(List<PaperType> paperTypes, List<Integer> packageUnits,
                          Map<String, List<Integer>> packageUnitsByType) {
    }

    @Transactional(readOnly = true)
    public Options options(Authentication authentication) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        List<PaperType> active = paperTypeRepository.findAllByCompanyId(companyId).stream()
                .filter(PaperType::isState)
                .toList();
        return new Options(active, sources.activePackageUnits(companyId),
                sources.activePackageUnitsByPaperType(companyId));
    }

    /** Avisos por tarifa (id → mensajes) para la lista y el formulario. */
    @Transactional(readOnly = true)
    public Map<String, List<String>> warnings(Authentication authentication) {
        return warnings(companyResolver.resolveCompanyId(authentication));
    }

    public Map<String, List<String>> warnings(String companyId) {
        List<CutRate> rates = repository.findAllByCompanyId(companyId);
        Map<String, PaperType> types = paperTypeRepository.findAllByCompanyId(companyId).stream()
                .collect(Collectors.toMap(PaperType::getPaperTypeId, Function.identity(), (a, b) -> a));
        List<Integer> units = sources.activePackageUnits(companyId);
        Function<String, String> typeName = id -> types.containsKey(id) ? types.get(id).getName() : null;
        Map<String, List<String>> groupProblems = CutChargeCalculator.validateGroups(rates, typeName);

        Map<String, List<String>> result = new HashMap<>();
        for (CutRate rate : rates) {
            List<String> list = new ArrayList<>();
            if (rate.getPaperTypeId() != null) {
                PaperType type = types.get(rate.getPaperTypeId());
                if (type == null) {
                    list.add("El tipo de papel ya no existe en Tipos de papel.");
                } else if (!type.isState()) {
                    list.add("El tipo de papel \"" + type.getName() + "\" está inactivo.");
                }
            }
            if (rate.getPackageUnit() == null) {
                list.add("Sin unidad de empaque: asígnela para que la tarifa se use.");
            } else if (!units.contains(rate.getPackageUnit())) {
                list.add("La unidad de empaque " + rate.getPackageUnit() + " ya no existe en Precios papel.");
            }
            if (rate.isState() && rate.getPackageUnit() != null) {
                List<String> problems = groupProblems.get(CutChargeCalculator.groupLabel(rate, typeName));
                if (problems != null) {
                    list.addAll(problems);
                }
            }
            if (!list.isEmpty()) {
                result.put(rate.getCutRateId(), list);
            }
        }
        return result;
    }

    /** "Probar tarifa": mismo cálculo que el registro de Corte. */
    @Transactional(readOnly = true)
    public CutChargeCalculator.CutCharge quote(
            String paperTypeId,
            Integer packageUnit,
            Integer sizesPerSheet,
            BigDecimal sheets,
            Authentication authentication
    ) {
        if (packageUnit == null || packageUnit <= 0) {
            throw new IllegalArgumentException("La unidad de empaque es obligatoria");
        }
        if (sizesPerSheet == null || sizesPerSheet <= 0) {
            throw new IllegalArgumentException("Los tamaños por pliego deben ser mayores que 0");
        }
        if (sheets == null || sheets.signum() < 0) {
            throw new IllegalArgumentException("Los pliegos no pueden ser negativos");
        }
        String companyId = companyResolver.resolveCompanyId(authentication);
        String typeLabel = paperTypeId == null || paperTypeId.isBlank()
                ? null
                : paperTypeRepository.findById(paperTypeId).map(PaperType::getName).orElse(null);
        return CutChargeCalculator.calculate(
                repository.findAllByCompanyId(companyId), paperTypeId, typeLabel, packageUnit, sizesPerSheet, sheets);
    }
}
