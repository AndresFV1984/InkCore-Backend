package com.inkcore.application.cutrate.usecase;

import com.inkcore.domain.cutrate.exception.CutRateConflictException;
import com.inkcore.domain.cutrate.model.CutRate;
import com.inkcore.domain.cutrate.ports.out.CutRateRepositoryPort;
import com.inkcore.domain.cutrate.ports.out.CutRateSourcesPort;
import com.inkcore.domain.papertype.model.PaperType;
import com.inkcore.domain.papertype.ports.out.PaperTypeRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CutRateRulesTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 4);

    private CutRateRepositoryPort repository;
    private PaperTypeRepositoryPort paperTypes;
    private CutRateSourcesPort sources;
    private CutRateRules rules;

    @BeforeEach
    void setUp() {
        repository = mock(CutRateRepositoryPort.class);
        paperTypes = mock(PaperTypeRepositoryPort.class);
        sources = mock(CutRateSourcesPort.class);
        rules = new CutRateRules(repository, paperTypes, sources);
        when(sources.activePackageUnits("c1")).thenReturn(List.of(100, 500));
        when(sources.activePackageUnitsByPaperType("c1")).thenReturn(java.util.Map.of("bond", List.of(100)));
        when(paperTypes.findById("bond")).thenReturn(Optional.of(PaperType.reconstitute("bond", "c1", "BOND", true, DAY)));
        when(paperTypes.findById("old")).thenReturn(Optional.of(PaperType.reconstitute("old", "c1", "VIEJO", false, DAY)));
        when(repository.existsByCompanyIdAndNameIgnoreCase(anyString(), anyString(), any())).thenReturn(false);
    }

    private static CutRate rate(String id, String type, Integer pkg, Integer from, Integer to) {
        return CutRate.createNew("c1", "Tramo " + id, 1, 10, new BigDecimal("15000"), true, DAY,
                new CutRate.Tier(type, pkg, from, to));
    }

    @Test
    void tipoYEmpaqueDebenExistirEnSusFuentes() {
        assertDoesNotThrow(() -> rules.requireValidSources(rate("a", "bond", 100, 1, 500), null));
        assertDoesNotThrow(() -> rules.requireValidSources(rate("a", null, 500, 1, null), null));

        CutRateConflictException noPkg = assertThrows(CutRateConflictException.class,
                () -> rules.requireValidSources(rate("a", "bond", null, 1, 500), null));
        assertEquals("La unidad de empaque es obligatoria", noPkg.getMessage());
        assertThrows(CutRateConflictException.class,
                () -> rules.requireValidSources(rate("a", "bond", 250, 1, 500), null));
        // 500 existe en Precios papel, pero no en papeles BOND: no se acepta para BOND.
        CutRateConflictException otherType = assertThrows(CutRateConflictException.class,
                () -> rules.requireValidSources(rate("a", "bond", 500, 1, 500), null));
        assertEquals("La unidad de empaque 500 no está registrada en Precios papel para papeles de este tipo",
                otherType.getMessage());
        assertThrows(CutRateConflictException.class,
                () -> rules.requireValidSources(rate("a", "old", 100, 1, 500), null));
        assertThrows(CutRateConflictException.class,
                () -> rules.requireValidSources(rate("a", "nope", 100, 1, 500), null));
    }

    @Test
    void tarifaConservada_siElTipoOEmpaqueDejanDeExistir_sePuedeSeguirEditando() {
        CutRate saved = rate("a", "old", 250, 1, 500);
        CutRate edited = saved.update("Tramo a", 1, 10, new BigDecimal("16000"), true,
                new CutRate.Tier("old", 250, 1, 500));
        assertDoesNotThrow(() -> rules.requireValidSources(edited, saved));
    }

    @Test
    void tramosQueSeCruzanEnElMismoGrupo_seRechazan_otroTipoOEmpaqueNo() {
        CutRate existing = rate("a", null, 100, 1, 500);
        when(repository.findAllByCompanyId("c1")).thenReturn(List.of(existing));

        CutRateConflictException ex = assertThrows(CutRateConflictException.class,
                () -> rules.requireUnique(rate("b", null, 100, 400, 1000)));
        assertEquals("CUT_RATE_TIER_OVERLAP", ex.getCode());
        assertDoesNotThrow(() -> rules.requireUnique(rate("c", null, 100, 501, 1000)));
        assertDoesNotThrow(() -> rules.requireUnique(rate("d", "bond", 100, 1, 500)));
        assertDoesNotThrow(() -> rules.requireUnique(rate("e", null, 500, 1, 500)));
    }
}
