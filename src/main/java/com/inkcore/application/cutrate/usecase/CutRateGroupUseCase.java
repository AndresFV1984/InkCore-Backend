package com.inkcore.application.cutrate.usecase;

import com.inkcore.application.shared.AuthenticatedCompanyResolver;
import com.inkcore.domain.cutrate.exception.CutRateConflictException;
import com.inkcore.domain.cutrate.model.CutRate;
import com.inkcore.domain.cutrate.ports.out.CutRateRepositoryPort;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Grupo de tramos de una tarifa de corte (mismo tipo de papel, empaque y rango de tamaños por pliego).
 * Se guarda completo en una transacción: empieza en 1 pliego, sin huecos y termina sin límite.
 * Cada tramo es una fila de cut_rates; los tramos quitados se inactivan o se eliminan.
 */
@Service
public class CutRateGroupUseCase {

    /** Tramo del grupo: cutRateId null = nuevo. */
    public record TierItem(String cutRateId, Integer sheetsFrom, Integer sheetsTo, BigDecimal cutValue) {
    }

    /**
     * @param removeIds     tramos del grupo que ya no están en el formulario
     * @param deleteRemoved true = eliminarlos (los usados en órdenes se inactivan); false = inactivarlos
     */
    public record GroupCommand(
            String name,
            String paperTypeId,
            Integer packageUnit,
            Integer minSizesPerSheet,
            Integer maxSizesPerSheet,
            Boolean state,
            List<TierItem> tiers,
            List<String> removeIds,
            boolean deleteRemoved
    ) {
    }

    /** notices: avisos para el usuario (p. ej. tramos que no se pudieron eliminar por estar en uso). */
    public record GroupResult(List<CutRate> rates, List<String> notices) {
    }

    private final CutRateRepositoryPort repository;
    private final CutRateRules rules;
    private final AuthenticatedCompanyResolver companyResolver;

    public CutRateGroupUseCase(
            CutRateRepositoryPort repository,
            CutRateRules rules,
            AuthenticatedCompanyResolver companyResolver
    ) {
        this.repository = repository;
        this.rules = rules;
        this.companyResolver = companyResolver;
    }

    @Transactional
    public GroupResult save(GroupCommand command, Authentication authentication) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        return save(companyId, command);
    }

    GroupResult save(String companyId, GroupCommand command) {
        String baseName = command.name() == null ? "" : command.name().trim();
        if (baseName.isEmpty()) {
            throw CutRateConflictException.invalidSource("El nombre es obligatorio");
        }
        List<TierItem> tiers = command.tiers() == null ? List.of() : command.tiers();
        requireContinuousTiers(tiers);
        boolean active = command.state() == null || command.state();

        Map<String, CutRate> byId = repository.findAllByCompanyId(companyId).stream()
                .collect(Collectors.toMap(CutRate::getCutRateId, Function.identity()));
        Set<String> removeIds = new LinkedHashSet<>(command.removeIds() == null ? List.of() : command.removeIds());
        Set<String> groupIds = new HashSet<>(removeIds);
        tiers.stream().map(TierItem::cutRateId).filter(Objects::nonNull).forEach(groupIds::add);
        for (String id : groupIds) {
            if (!byId.containsKey(id)) {
                throw new ResourceNotFoundException("CUT_RATE_NOT_FOUND", "Tarifa de corte no encontrada");
            }
        }

        List<CutRate> candidates = new ArrayList<>();
        CutRate previous = null;
        for (TierItem item : tiers) {
            CutRate.Tier tier = new CutRate.Tier(command.paperTypeId(), command.packageUnit(), item.sheetsFrom(), item.sheetsTo());
            String name = tierName(baseName, item.sheetsFrom(), item.sheetsTo());
            CutRate existing = item.cutRateId() == null ? null : byId.get(item.cutRateId());
            if (previous == null && existing != null) {
                previous = existing;
            }
            candidates.add(existing == null
                    ? CutRate.createNew(companyId, name, command.minSizesPerSheet(), command.maxSizesPerSheet(),
                    item.cutValue(), active, LocalDate.now(), tier)
                    : existing.update(name, command.minSizesPerSheet(), command.maxSizesPerSheet(),
                    item.cutValue(), active, tier));
        }
        rules.requireValidSources(candidates.get(0), previous);
        List<CutRate> others = byId.values().stream()
                .filter(rate -> !groupIds.contains(rate.getCutRateId()))
                .toList();
        for (CutRate candidate : candidates) {
            rules.requireUniqueAmong(candidate, others);
        }

        List<String> notices = new ArrayList<>();
        Set<String> finalNames = candidates.stream()
                .map(c -> c.getName().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
        for (String id : removeIds) {
            CutRate removed = byId.get(id);
            if (command.deleteRemoved() && !repository.isReferenced(id)) {
                repository.delete(id);
                continue;
            }
            if (command.deleteRemoved()) {
                notices.add("El tramo «" + removed.getName() + "» ya se usó en órdenes de producción; quedó inactivo.");
            }
            String keepName = finalNames.contains(removed.getName().toLowerCase(Locale.ROOT))
                    ? inactiveName(removed)
                    : removed.getName();
            repository.save(removed.update(keepName, removed.getMinSizesPerSheet(), removed.getMaxSizesPerSheet(),
                    removed.getCutValue(), false));
        }
        // Nombre único (company_id, name) no diferible: nombres temporales antes de los definitivos.
        for (CutRate candidate : candidates) {
            CutRate existing = byId.get(candidate.getCutRateId());
            if (existing != null && !existing.getName().equalsIgnoreCase(candidate.getName())) {
                repository.save(existing.update("~" + existing.getCutRateId(), existing.getMinSizesPerSheet(),
                        existing.getMaxSizesPerSheet(), existing.getCutValue(), existing.isState()));
            }
        }
        repository.flush();
        List<CutRate> saved = candidates.stream().map(repository::save).toList();
        repository.flush();
        return new GroupResult(saved, notices);
    }

    /** Elimina los tramos indicados; los usados en órdenes de producción se inactivan. */
    @Transactional
    public List<String> delete(List<String> cutRateIds, Authentication authentication) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        List<String> notices = new ArrayList<>();
        for (String id : cutRateIds == null ? List.<String>of() : cutRateIds) {
            CutRate rate = repository.findById(id)
                    .filter(r -> companyId.equals(r.getCompanyId()))
                    .orElseThrow(() -> new ResourceNotFoundException("CUT_RATE_NOT_FOUND", "Tarifa de corte no encontrada"));
            if (repository.isReferenced(id)) {
                repository.save(rate.update(rate.getName(), rate.getMinSizesPerSheet(), rate.getMaxSizesPerSheet(),
                        rate.getCutValue(), false));
                notices.add("El tramo «" + rate.getName() + "» ya se usó en órdenes de producción; quedó inactivo.");
            } else {
                repository.delete(id);
            }
        }
        repository.flush();
        return notices;
    }

    /** Debe empezar en 1, sin huecos ni cruces, valores mayores que 0 y terminar sin límite. */
    static void requireContinuousTiers(List<TierItem> tiers) {
        if (tiers.isEmpty()) {
            throw CutRateConflictException.invalidSource("Agregue al menos un tramo de pliegos");
        }
        int expectedFrom = 1;
        for (int i = 0; i < tiers.size(); i++) {
            TierItem tier = tiers.get(i);
            boolean last = i == tiers.size() - 1;
            int from = tier.sheetsFrom() == null ? 1 : tier.sheetsFrom();
            if (from != expectedFrom) {
                throw CutRateConflictException.invalidSource("El tramo " + (i + 1) + " debe empezar en "
                        + expectedFrom + " pliegos (el anterior + 1)");
            }
            if (tier.cutValue() == null || tier.cutValue().signum() <= 0) {
                throw CutRateConflictException.invalidSource("El valor corte por empaque del tramo " + (i + 1)
                        + " debe ser mayor que 0");
            }
            if (last) {
                if (tier.sheetsTo() != null) {
                    throw CutRateConflictException.invalidSource("El último tramo debe quedar sin límite (\"Pliegos hasta\" vacío)");
                }
            } else {
                if (tier.sheetsTo() == null || tier.sheetsTo() < from) {
                    throw CutRateConflictException.invalidSource("\"Pliegos hasta\" del tramo " + (i + 1)
                            + " debe ser mayor o igual que " + from);
                }
                expectedFrom = tier.sheetsTo() + 1;
            }
        }
    }

    /** Nombre del grupo + tramo: "Genérico · 1 a 100" / "Genérico · 1.001 en adelante". */
    static String tierName(String baseName, Integer sheetsFrom, Integer sheetsTo) {
        int from = sheetsFrom == null ? 1 : sheetsFrom;
        String label = sheetsTo == null
                ? format(from) + " en adelante"
                : format(from) + " a " + format(sheetsTo);
        String name = baseName + " · " + label;
        return name.length() <= 150 ? name : name.substring(0, 150);
    }

    private static String inactiveName(CutRate rate) {
        String suffix = " (inactiva " + rate.getCutRateId().substring(0, Math.min(8, rate.getCutRateId().length())) + ")";
        String base = rate.getName();
        return (base.length() + suffix.length() <= 150 ? base : base.substring(0, 150 - suffix.length())) + suffix;
    }

    private static String format(int value) {
        return String.format(Locale.forLanguageTag("es-CO"), "%,d", value);
    }
}
