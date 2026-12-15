package com.inkcore.application.printingrate.usecase;

import com.inkcore.application.shared.AuthenticatedCompanyResolver;
import com.inkcore.domain.printingrate.exception.PrintingThousandRateConflictException;
import com.inkcore.domain.printingrate.model.PrintingInkType;
import com.inkcore.domain.printingrate.model.PrintingThousandRate;
import com.inkcore.domain.printingrate.ports.out.PrintingThousandRateRepositoryPort;
import com.inkcore.domain.productionorder.model.FlipType;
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
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Tarifas por millar de Impresión. Cada tarifa es un grupo de tramos de hojas impresas (mismo funcionamiento
 * que Tarifas de procesos) para un tipo de tinta (Color básico / Pantone) y un volteo (sin volteo, pinza o
 * escuadra). Puede haber varias activas por combinación: Impresión usa la preferida del tipo de tinta y permite
 * elegir otra en cada registro.
 */
@Service
public class PrintingThousandRateUseCase {

    /** Tramo del grupo: rateId null = nuevo. */
    public record TierItem(String rateId, Integer unitsFrom, Integer unitsTo, BigDecimal valuePerThousand) {
    }

    /**
     * @param rateGroupId   grupo existente; null = tarifa nueva
     * @param removeIds     tramos del grupo que ya no están en el formulario
     * @param deleteRemoved true = eliminarlos (los usados en órdenes se inactivan); false = inactivarlos
     * @param preferred     tarifa preferida de su tipo de tinta; null = conservar la marca actual del grupo
     */
    public record GroupCommand(
            String rateGroupId,
            PrintingInkType inkType,
            FlipType flipType,
            String name,
            Boolean state,
            List<TierItem> tiers,
            List<String> removeIds,
            boolean deleteRemoved,
            Boolean preferred
    ) {
        public GroupCommand(String rateGroupId, PrintingInkType inkType, FlipType flipType, String name,
                            Boolean state, List<TierItem> tiers, List<String> removeIds, boolean deleteRemoved) {
            this(rateGroupId, inkType, flipType, name, state, tiers, removeIds, deleteRemoved, null);
        }
    }

    public record GroupResult(List<PrintingThousandRate> rates, List<String> notices) {
    }

    private final PrintingThousandRateRepositoryPort repository;
    private final AuthenticatedCompanyResolver companyResolver;

    public PrintingThousandRateUseCase(
            PrintingThousandRateRepositoryPort repository,
            AuthenticatedCompanyResolver companyResolver
    ) {
        this.repository = repository;
        this.companyResolver = companyResolver;
    }

    @Transactional(readOnly = true)
    public List<PrintingThousandRate> list(Boolean state, Authentication authentication) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        return repository.findAllByCompanyId(companyId).stream()
                .filter(rate -> state == null || rate.state() == state)
                .toList();
    }

    @Transactional
    public GroupResult save(GroupCommand command, Authentication authentication) {
        return save(companyResolver.resolveCompanyId(authentication), command);
    }

    GroupResult save(String companyId, GroupCommand command) {
        PrintingInkType inkType = command.inkType();
        if (inkType == null) {
            throw PrintingThousandRateConflictException.invalid("El tipo (Color básico o Pantone) es obligatorio");
        }
        FlipType flipType = command.flipType();
        if (flipType == null) {
            throw PrintingThousandRateConflictException.invalid("El volteo es obligatorio");
        }
        String name = command.name() == null ? "" : command.name().trim();
        if (name.isEmpty()) {
            throw PrintingThousandRateConflictException.invalid("El nombre es obligatorio");
        }
        if (name.length() > 150) {
            name = name.substring(0, 150);
        }
        List<TierItem> tiers = command.tiers() == null ? List.of() : command.tiers();
        requireContinuousTiers(tiers);
        boolean active = command.state() == null || command.state();

        List<PrintingThousandRate> all = repository.findAllByCompanyId(companyId);
        Map<String, PrintingThousandRate> byId = all.stream()
                .collect(Collectors.toMap(PrintingThousandRate::printingThousandRateId, Function.identity()));
        String groupId = command.rateGroupId() == null || command.rateGroupId().isBlank()
                ? UUID.randomUUID().toString() : command.rateGroupId().trim();

        Set<String> removeIds = new LinkedHashSet<>(command.removeIds() == null ? List.of() : command.removeIds());
        Set<String> touched = new HashSet<>(removeIds);
        tiers.stream().map(TierItem::rateId).filter(Objects::nonNull).forEach(touched::add);
        for (String id : touched) {
            PrintingThousandRate existing = byId.get(id);
            if (existing == null || !existing.rateGroupId().equals(groupId)) {
                throw new ResourceNotFoundException("PRINTING_THOUSAND_RATE_NOT_FOUND",
                        "Tramo de tarifa por millar no encontrado");
            }
        }

        final String finalName = name;
        List<PrintingThousandRate> others = all.stream().filter(r -> !r.rateGroupId().equals(groupId)).toList();
        // Nombre único entre las tarifas activas del mismo tipo y volteo: pinza y escuadra pueden llamarse igual.
        others.stream()
                .filter(r -> r.state() && r.inkType() == inkType && r.flipType() == flipType)
                .filter(r -> r.name().trim().toLowerCase(Locale.ROOT).equals(finalName.toLowerCase(Locale.ROOT)))
                .findFirst()
                .ifPresent(r -> {
                    throw PrintingThousandRateConflictException.duplicateName(finalName);
                });

        boolean currentPreferred = all.stream()
                .anyMatch(r -> r.rateGroupId().equals(groupId) && r.state() && r.preferred());
        String key = finalName.toLowerCase(Locale.ROOT);
        boolean isNewGroup = all.stream().noneMatch(r -> r.rateGroupId().equals(groupId));
        if (command.preferred() == null && isNewGroup) {
            // Tarifa nueva: preferida si es la primera de su tipo de tinta, o si es otro volteo de la preferida.
            boolean firstOfInkType = others.stream().noneMatch(r -> r.inkType() == inkType);
            boolean volteoOfPreferred = others.stream().anyMatch(r -> r.preferred() && r.inkType() == inkType
                    && r.name().trim().toLowerCase(Locale.ROOT).equals(key));
            currentPreferred = firstOfInkType || volteoOfPreferred;
        }
        boolean preferred = active && (command.preferred() == null ? currentPreferred : command.preferred());
        if (preferred) {
            // Una tarifa preferida por tipo de tinta: se desmarcan las de otro nombre (sus volteos comparten nombre).
            others.stream()
                    .filter(r -> r.preferred() && r.inkType() == inkType
                            && !r.name().trim().toLowerCase(Locale.ROOT).equals(key))
                    .forEach(r -> repository.save(r.withPreferred(false)));
        }

        List<String> notices = new ArrayList<>();
        for (String id : removeIds) {
            PrintingThousandRate removed = byId.get(id);
            if (command.deleteRemoved() && !repository.isReferenced(id)) {
                repository.delete(id);
                continue;
            }
            if (command.deleteRemoved()) {
                notices.add("El tramo " + tierLabel(removed) + " ya se usó en órdenes de producción; quedó inactivo.");
            }
            repository.save(removed.detachedInactive(UUID.randomUUID().toString()));
        }

        LocalDate today = LocalDate.now();
        List<PrintingThousandRate> saved = new ArrayList<>();
        for (TierItem item : tiers) {
            PrintingThousandRate existing = item.rateId() == null ? null : byId.get(item.rateId());
            saved.add(repository.save(new PrintingThousandRate(
                    existing == null ? UUID.randomUUID().toString() : existing.printingThousandRateId(),
                    groupId,
                    companyId,
                    inkType,
                    flipType,
                    finalName,
                    item.unitsFrom() == null ? 1 : item.unitsFrom(),
                    item.unitsTo(),
                    item.valuePerThousand(),
                    active,
                    existing == null ? today : existing.creationDate(),
                    preferred
            )));
        }
        repository.flush();
        return new GroupResult(saved, notices);
    }

    /** Elimina los tramos indicados; los usados en órdenes de producción se inactivan. */
    @Transactional
    public List<String> delete(List<String> rateIds, Authentication authentication) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        List<String> notices = new ArrayList<>();
        for (String id : rateIds == null ? List.<String>of() : rateIds) {
            PrintingThousandRate rate = repository.findById(id)
                    .filter(r -> companyId.equals(r.companyId()))
                    .orElseThrow(() -> new ResourceNotFoundException("PRINTING_THOUSAND_RATE_NOT_FOUND",
                            "Tramo de tarifa por millar no encontrado"));
            if (repository.isReferenced(id)) {
                repository.save(rate.withState(false));
                notices.add("El tramo " + tierLabel(rate) + " de «" + rate.name()
                        + "» ya se usó en órdenes de producción; quedó inactivo.");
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
            throw PrintingThousandRateConflictException.invalid("Agregue al menos un tramo de hojas");
        }
        int expectedFrom = 1;
        for (int i = 0; i < tiers.size(); i++) {
            TierItem tier = tiers.get(i);
            boolean last = i == tiers.size() - 1;
            int from = tier.unitsFrom() == null ? 1 : tier.unitsFrom();
            if (from != expectedFrom) {
                throw PrintingThousandRateConflictException.invalid("El tramo " + (i + 1) + " debe empezar en "
                        + expectedFrom + " hojas (el anterior + 1)");
            }
            if (tier.valuePerThousand() == null || tier.valuePerThousand().signum() <= 0) {
                throw PrintingThousandRateConflictException.invalid("El valor por millar del tramo " + (i + 1)
                        + " debe ser mayor que 0");
            }
            if (last) {
                if (tier.unitsTo() != null) {
                    throw PrintingThousandRateConflictException.invalid(
                            "El último tramo debe quedar sin límite (\"Hojas hasta\" vacío)");
                }
            } else {
                if (tier.unitsTo() == null || tier.unitsTo() < from) {
                    throw PrintingThousandRateConflictException.invalid("\"Hojas hasta\" del tramo " + (i + 1)
                            + " debe ser mayor o igual que " + from);
                }
                expectedFrom = tier.unitsTo() + 1;
            }
        }
    }

    private static String tierLabel(PrintingThousandRate rate) {
        String from = String.format(Locale.forLanguageTag("es-CO"), "%,d", rate.unitsFrom());
        return rate.unitsTo() == null
                ? from + " en adelante"
                : from + " a " + String.format(Locale.forLanguageTag("es-CO"), "%,d", rate.unitsTo());
    }
}
