package com.inkcore.application.cutrate.usecase;

import com.inkcore.application.shared.AuthenticatedCompanyResolver;
import com.inkcore.domain.cutrate.exception.CutRateConflictException;
import com.inkcore.domain.cutrate.model.CutRate;
import com.inkcore.domain.cutrate.ports.out.CutRateRepositoryPort;
import com.inkcore.domain.cutrate.ports.out.CutRateSourcesPort;
import com.inkcore.domain.papertype.ports.out.PaperTypeRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CutRateGroupUseCaseTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 4);

    private CutRateRepositoryPort repository;
    private CutRateGroupUseCase useCase;
    private final List<CutRate> stored = new ArrayList<>();

    @BeforeEach
    void setUp() {
        repository = mock(CutRateRepositoryPort.class);
        CutRateSourcesPort sources = mock(CutRateSourcesPort.class);
        when(sources.activePackageUnits("c1")).thenReturn(List.of(100, 500));
        when(sources.activePackageUnitsByPaperType("c1")).thenReturn(Map.of());
        CutRateRules rules = new CutRateRules(repository, mock(PaperTypeRepositoryPort.class), sources);
        useCase = new CutRateGroupUseCase(repository, rules, mock(AuthenticatedCompanyResolver.class));
        when(repository.findAllByCompanyId("c1")).thenAnswer(inv -> List.copyOf(stored));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private static CutRateGroupUseCase.TierItem tier(String id, Integer from, Integer to, String value) {
        return new CutRateGroupUseCase.TierItem(id, from, to, new BigDecimal(value));
    }

    private static CutRateGroupUseCase.GroupCommand group(List<CutRateGroupUseCase.TierItem> tiers,
                                                          List<String> removeIds, boolean delete) {
        return new CutRateGroupUseCase.GroupCommand("Genérico", null, 100, 1, 30, true, tiers, removeIds, delete);
    }

    @Test
    void creaElGrupoCompleto_conNombrePorTramo() {
        CutRateGroupUseCase.GroupResult result = useCase.save("c1", group(List.of(
                tier(null, 1, 100, "7000"),
                tier(null, 101, 1000, "6000"),
                tier(null, 1001, null, "5000")), List.of(), false));

        assertEquals(List.of("Genérico · 1 a 100", "Genérico · 101 a 1.000", "Genérico · 1.001 en adelante"),
                result.rates().stream().map(CutRate::getName).toList());
        assertEquals(100, result.rates().get(0).getPackageUnit());
        assertTrue(result.rates().stream().allMatch(CutRate::isState));
    }

    @Test
    void rechazaHuecosInicioDistintoDeUnoYUltimoConLimite() {
        assertThrows(CutRateConflictException.class, () -> useCase.save("c1", group(List.of(
                tier(null, 1, 100, "7000"), tier(null, 150, null, "6000")), List.of(), false)));
        assertThrows(CutRateConflictException.class, () -> useCase.save("c1", group(List.of(
                tier(null, 2, null, "7000")), List.of(), false)));
        CutRateConflictException ex = assertThrows(CutRateConflictException.class, () -> useCase.save("c1", group(List.of(
                tier(null, 1, 100, "7000")), List.of(), false)));
        assertEquals("El último tramo debe quedar sin límite (\"Pliegos hasta\" vacío)", ex.getMessage());
    }

    @Test
    void tramosQuitados_seEliminanSiNoSeUsan_ySeInactivanSiEstanEnUnaOrden() {
        CutRate first = CutRate.createNew("c1", "Genérico · 1 a 100", 1, 30, new BigDecimal("7000"), true, DAY,
                new CutRate.Tier(null, 100, 1, 100));
        CutRate used = CutRate.createNew("c1", "Genérico · 101 a 500", 1, 30, new BigDecimal("6000"), true, DAY,
                new CutRate.Tier(null, 100, 101, 500));
        CutRate unused = CutRate.createNew("c1", "Genérico · 501 en adelante", 1, 30, new BigDecimal("5000"), true, DAY,
                new CutRate.Tier(null, 100, 501, null));
        stored.addAll(List.of(first, used, unused));
        when(repository.isReferenced(used.getCutRateId())).thenReturn(true);

        CutRateGroupUseCase.GroupResult result = useCase.save("c1", group(List.of(
                tier(first.getCutRateId(), 1, 100, "7000"),
                tier(null, 101, null, "5500")), List.of(used.getCutRateId(), unused.getCutRateId()), true));

        verify(repository).delete(unused.getCutRateId());
        verify(repository, never()).delete(used.getCutRateId());
        assertEquals(1, result.notices().size());
        ArgumentCaptor<CutRate> saved = ArgumentCaptor.forClass(CutRate.class);
        verify(repository, atLeastOnce()).save(saved.capture());
        CutRate inactivated = saved.getAllValues().stream()
                .filter(r -> r.getCutRateId().equals(used.getCutRateId()))
                .findFirst().orElseThrow();
        assertFalse(inactivated.isState());
        assertEquals("Genérico · 101 en adelante", result.rates().get(1).getName());
    }

    @Test
    void choqueConOtroGrupo_seRechaza() {
        stored.add(CutRate.createNew("c1", "Otro", 20, 40, new BigDecimal("7000"), true, DAY,
                new CutRate.Tier(null, 100, 1, null)));
        assertThrows(CutRateConflictException.class, () -> useCase.save("c1", group(List.of(
                tier(null, 1, null, "7000")), List.of(), false)));
    }
}
