package com.inkcore.application.postpressrate.usecase;

import com.inkcore.application.shared.AuthenticatedCompanyResolver;
import com.inkcore.domain.finish.model.Finish;
import com.inkcore.domain.finish.ports.out.FinishRepositoryPort;
import com.inkcore.domain.finishingprocess.model.FinishingProcess;
import com.inkcore.domain.finishingprocess.ports.out.FinishingProcessRepositoryPort;
import com.inkcore.domain.postpressrate.exception.PostpressThousandRateConflictException;
import com.inkcore.domain.postpressrate.model.PostpressThousandRate;
import com.inkcore.domain.postpressrate.ports.out.PostpressThousandRateRepositoryPort;
import com.inkcore.domain.postpressrate.service.PostpressThousandChargeCalculator;
import com.inkcore.domain.productionorder.model.PostpressType;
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
 * Tarifas por millar de Terminados y Acabados. Cada tarifa es un grupo de tramos de tamaños buenos
 * (mismo funcionamiento que Tarifas de corte) para un terminado/acabado concreto o genérica (todos).
 * Un ítem (o las genéricas) puede tener varias tarifas activas; una es la preferida (la que usa la OP por
 * defecto). La primera tarifa activa de un ítem queda preferida.
 */
@Service
public class PostpressThousandRateUseCase {

    /** Tramo del grupo: rateId null = nuevo. */
    public record TierItem(String rateId, Integer unitsFrom, Integer unitsTo, BigDecimal valuePerThousand) {
    }

    /**
     * @param rateGroupId   grupo existente; null = tarifa nueva
     * @param removeIds     tramos del grupo que ya no están en el formulario
     * @param deleteRemoved true = eliminarlos (los usados en órdenes se inactivan); false = inactivarlos
     */
    public record GroupCommand(
            String rateGroupId,
            PostpressType postpressType,
            String catalogItemId,
            String name,
            Boolean state,
            List<TierItem> tiers,
            List<String> removeIds,
            boolean deleteRemoved,
            /** true = preferida de su ítem (desmarca las demás); false = no preferida; null = sin cambio. */
            Boolean preferred
    ) {
        public GroupCommand(String rateGroupId, PostpressType postpressType, String catalogItemId, String name,
                            Boolean state, List<TierItem> tiers, List<String> removeIds, boolean deleteRemoved) {
            this(rateGroupId, postpressType, catalogItemId, name, state, tiers, removeIds, deleteRemoved, null);
        }
    }

    public record GroupResult(List<PostpressThousandRate> rates, List<String> notices) {
    }

    private final PostpressThousandRateRepositoryPort repository;
    private final FinishRepositoryPort finishRepository;
    private final FinishingProcessRepositoryPort finishingProcessRepository;
    private final AuthenticatedCompanyResolver companyResolver;

    public PostpressThousandRateUseCase(
            PostpressThousandRateRepositoryPort repository,
            FinishRepositoryPort finishRepository,
            FinishingProcessRepositoryPort finishingProcessRepository,
            AuthenticatedCompanyResolver companyResolver
    ) {
        this.repository = repository;
        this.finishRepository = finishRepository;
        this.finishingProcessRepository = finishingProcessRepository;
        this.companyResolver = companyResolver;
    }

    @Transactional(readOnly = true)
    public List<PostpressThousandRate> list(PostpressType type, Boolean state, Authentication authentication) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        return repository.findAllByCompanyId(companyId, type).stream()
                .filter(rate -> state == null || rate.state() == state)
                .toList();
    }

    /** Avisos por grupo: ítem inexistente, inactivo o sin «Aplica tarifa por millar». */
    @Transactional(readOnly = true)
    public Map<String, List<String>> warnings(List<PostpressThousandRate> rates, Authentication authentication) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        Map<String, List<String>> result = new java.util.HashMap<>();
        for (PostpressThousandRate rate : rates) {
            if (rate.catalogItemId() == null || result.containsKey(rate.rateGroupId())) {
                continue;
            }
            List<String> list = new ArrayList<>();
            CatalogItem item = findItem(companyId, rate.postpressType(), rate.catalogItemId());
            String kind = rate.postpressType() == PostpressType.FINISHED_PRODUCT ? "terminado" : "acabado";
            if (item == null) {
                list.add("El " + kind + " de esta tarifa ya no existe en el catálogo.");
            } else {
                if (!item.active()) {
                    list.add("El " + kind + " «" + item.name() + "» está inactivo.");
                }
                if (!item.appliesThousandRate()) {
                    list.add("El " + kind + " «" + item.name() + "» no tiene marcado «Aplica tarifa por millar»; "
                            + "en producción se sigue cobrando por cm².");
                }
            }
            result.put(rate.rateGroupId(), list);
        }
        return result;
    }

    @Transactional
    public GroupResult save(GroupCommand command, Authentication authentication) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        return save(companyId, command);
    }

    GroupResult save(String companyId, GroupCommand command) {
        PostpressType type = command.postpressType();
        if (type == null) {
            throw PostpressThousandRateConflictException.invalid("El tipo (Terminados o Acabados) es obligatorio");
        }
        String name = command.name() == null ? "" : command.name().trim();
        if (name.isEmpty()) {
            throw PostpressThousandRateConflictException.invalid("El nombre es obligatorio");
        }
        if (name.length() > 150) {
            name = name.substring(0, 150);
        }
        String itemId = command.catalogItemId() == null || command.catalogItemId().isBlank()
                ? null : command.catalogItemId().trim();
        if (itemId != null && findItem(companyId, type, itemId) == null) {
            throw PostpressThousandRateConflictException.invalid(type == PostpressType.FINISHED_PRODUCT
                    ? "El terminado elegido no existe en el catálogo"
                    : "El acabado elegido no existe en el catálogo");
        }
        List<TierItem> tiers = command.tiers() == null ? List.of() : command.tiers();
        requireContinuousTiers(tiers);
        boolean active = command.state() == null || command.state();

        List<PostpressThousandRate> all = repository.findAllByCompanyId(companyId, type);
        Map<String, PostpressThousandRate> byId = all.stream()
                .collect(Collectors.toMap(PostpressThousandRate::postpressThousandRateId, Function.identity()));
        String groupId = command.rateGroupId() == null || command.rateGroupId().isBlank()
                ? UUID.randomUUID().toString() : command.rateGroupId().trim();

        Set<String> removeIds = new LinkedHashSet<>(command.removeIds() == null ? List.of() : command.removeIds());
        Set<String> touched = new HashSet<>(removeIds);
        tiers.stream().map(TierItem::rateId).filter(Objects::nonNull).forEach(touched::add);
        for (String id : touched) {
            PostpressThousandRate existing = byId.get(id);
            if (existing == null || !existing.rateGroupId().equals(groupId)) {
                throw new ResourceNotFoundException("POSTPRESS_THOUSAND_RATE_NOT_FOUND", "Tramo de tarifa por millar no encontrado");
            }
        }

        final String finalName = name;
        // Nombre único entre las tarifas activas (los tramos retirados quedan inactivos con su nombre).
        List<PostpressThousandRate> others = all.stream().filter(r -> !r.rateGroupId().equals(groupId)).toList();
        others.stream()
                .filter(r -> r.state() && r.name().trim().toLowerCase(Locale.ROOT).equals(finalName.toLowerCase(Locale.ROOT)))
                .findFirst()
                .ifPresent(r -> {
                    throw PostpressThousandRateConflictException.duplicateName(finalName);
                });

        // Preferida: la pedida; si no se indica, la actual del grupo; una tarifa nueva lo es si es la primera
        // activa de su ítem. Nunca una inactiva. Al marcarla se desmarcan las demás del mismo ítem.
        boolean existingGroup = all.stream().anyMatch(r -> r.rateGroupId().equals(groupId));
        boolean currentPreferred = all.stream().anyMatch(r -> r.rateGroupId().equals(groupId) && r.preferred());
        boolean sameItemActiveExists = others.stream()
                .anyMatch(r -> r.state() && Objects.equals(r.catalogItemId(), itemId));
        boolean preferred = active && (command.preferred() != null
                ? command.preferred()
                : existingGroup ? currentPreferred : !sameItemActiveExists);
        if (preferred) {
            others.stream()
                    .filter(r -> r.preferred() && Objects.equals(r.catalogItemId(), itemId))
                    .forEach(r -> repository.save(r.withPreferred(false)));
        }

        List<String> notices = new ArrayList<>();
        for (String id : removeIds) {
            PostpressThousandRate removed = byId.get(id);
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
        List<PostpressThousandRate> saved = new ArrayList<>();
        for (TierItem item : tiers) {
            PostpressThousandRate existing = item.rateId() == null ? null : byId.get(item.rateId());
            saved.add(repository.save(new PostpressThousandRate(
                    existing == null ? UUID.randomUUID().toString() : existing.postpressThousandRateId(),
                    groupId,
                    companyId,
                    type,
                    itemId,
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
            PostpressThousandRate rate = repository.findById(id)
                    .filter(r -> companyId.equals(r.companyId()))
                    .orElseThrow(() -> new ResourceNotFoundException("POSTPRESS_THOUSAND_RATE_NOT_FOUND",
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

    /** Cobro por millar para una línea de Terminados/Acabados (lanza MissingThousandRateException si no hay tarifa). */
    @Transactional(readOnly = true)
    public PostpressThousandChargeCalculator.Charge charge(
            String companyId, PostpressType type, String catalogItemId, String itemName, int units) {
        return PostpressThousandChargeCalculator.calculate(
                repository.findAllByCompanyId(companyId, type), catalogItemId, itemName, units);
    }

    /** Debe empezar en 1, sin huecos ni cruces, valores mayores que 0 y terminar sin límite. */
    static void requireContinuousTiers(List<TierItem> tiers) {
        if (tiers.isEmpty()) {
            throw PostpressThousandRateConflictException.invalid("Agregue al menos un tramo de unidades");
        }
        int expectedFrom = 1;
        for (int i = 0; i < tiers.size(); i++) {
            TierItem tier = tiers.get(i);
            boolean last = i == tiers.size() - 1;
            int from = tier.unitsFrom() == null ? 1 : tier.unitsFrom();
            if (from != expectedFrom) {
                throw PostpressThousandRateConflictException.invalid("El tramo " + (i + 1) + " debe empezar en "
                        + expectedFrom + " unidades (el anterior + 1)");
            }
            if (tier.valuePerThousand() == null || tier.valuePerThousand().signum() <= 0) {
                throw PostpressThousandRateConflictException.invalid("El valor por millar del tramo " + (i + 1)
                        + " debe ser mayor que 0");
            }
            if (last) {
                if (tier.unitsTo() != null) {
                    throw PostpressThousandRateConflictException.invalid(
                            "El último tramo debe quedar sin límite (\"Unidades hasta\" vacío)");
                }
            } else {
                if (tier.unitsTo() == null || tier.unitsTo() < from) {
                    throw PostpressThousandRateConflictException.invalid("\"Unidades hasta\" del tramo " + (i + 1)
                            + " debe ser mayor o igual que " + from);
                }
                expectedFrom = tier.unitsTo() + 1;
            }
        }
    }

    private record CatalogItem(String name, boolean active, boolean appliesThousandRate) {
    }

    private CatalogItem findItem(String companyId, PostpressType type, String itemId) {
        if (type == PostpressType.FINISHED_PRODUCT) {
            Finish finish = finishRepository.findById(itemId).orElse(null);
            return finish == null || !companyId.equals(finish.getCompanyId())
                    ? null : new CatalogItem(finish.getName(), finish.isState(), finish.isAppliesThousandRate());
        }
        FinishingProcess process = finishingProcessRepository.findById(itemId).orElse(null);
        return process == null || !companyId.equals(process.getCompanyId())
                ? null : new CatalogItem(process.getName(), process.isState(), process.isAppliesThousandRate());
    }

    private static String tierLabel(PostpressThousandRate rate) {
        String from = String.format(Locale.forLanguageTag("es-CO"), "%,d", rate.unitsFrom());
        return rate.unitsTo() == null
                ? from + " en adelante"
                : from + " a " + String.format(Locale.forLanguageTag("es-CO"), "%,d", rate.unitsTo());
    }
}
