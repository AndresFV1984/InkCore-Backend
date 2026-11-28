package com.inkcore.application.machine.usecase;

import com.inkcore.domain.machine.model.Machine;
import com.inkcore.domain.machine.model.MachineType;
import com.inkcore.domain.machine.model.PrintSheetLimits;
import com.inkcore.domain.machine.ports.out.MachineRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * La preferida es una sola para el grupo de impresión: {@code impresion} e {@code impresion-preajuste}
 * (CPC) cuentan como el mismo tipo; el resto de tipos sigue siendo único por sí mismo.
 */
@ExtendWith(MockitoExtension.class)
class MachinePreferredGroupUseCaseTest {

    private static final String COMPANY = "company-1";
    private static final String USER = "user-1";

    @Mock
    private MachineRepositoryPort repository;
    @Mock
    private MachineSupport support;
    @Mock
    private Authentication authentication;

    private Clock clock;
    private CreateMachineUseCase createUseCase;
    private UpdateMachineUseCase updateUseCase;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(Instant.parse("2026-11-26T12:00:00Z"), ZoneOffset.UTC);
        when(support.companyId(authentication)).thenReturn(COMPANY);
        when(support.userId(authentication)).thenReturn(USER);
        createUseCase = new CreateMachineUseCase(repository, support, clock);
        updateUseCase = new UpdateMachineUseCase(repository, support, clock);
    }

    // ---- crear ----

    @Test
    void creatingPreferredCpcMachineClearsPreferredOfBothPrintingTypes() {
        saveReturnsArgument();

        Machine created = createUseCase.execute(createCommand("GTO CPC", "impresion-preajuste", true), authentication);

        assertTrue(created.isPreferred());
        verify(repository).clearPreferredForType(eq(COMPANY), eq("impresion"), anyString());
        verify(repository).clearPreferredForType(eq(COMPANY), eq("impresion-preajuste"), anyString());
    }

    @Test
    void creatingPreferredImpresionMachineClearsPreferredOfBothPrintingTypes() {
        saveReturnsArgument();

        createUseCase.execute(createCommand("Offset", "impresion", true), authentication);

        verify(repository).clearPreferredForType(eq(COMPANY), eq("impresion"), anyString());
        verify(repository).clearPreferredForType(eq(COMPANY), eq("impresion-preajuste"), anyString());
    }

    @Test
    void creatingPreferredMachineOfOtherTypeOnlyClearsItsOwnType() {
        saveReturnsArgument();

        createUseCase.execute(createCommand("Guillotina", "corte-papel", true), authentication);

        verify(repository).clearPreferredForType(eq(COMPANY), eq("corte-papel"), anyString());
        verify(repository, never()).clearPreferredForType(eq(COMPANY), eq("impresion"), anyString());
        verify(repository, never()).clearPreferredForType(eq(COMPANY), eq("impresion-preajuste"), anyString());
    }

    @Test
    void firstCpcMachineIsNotPreferredWhenImpresionAlreadyHasOne() {
        saveReturnsArgument();
        when(repository.existsPreferredByCompanyIdAndMachineType(COMPANY, "impresion")).thenReturn(true);

        Machine created = createUseCase.execute(createCommand("GTO CPC", "impresion-preajuste", null), authentication);

        assertFalse(created.isPreferred());
        verify(repository, never()).clearPreferredForType(anyString(), anyString(), anyString());
    }

    @Test
    void firstPrintingMachineBecomesPreferredWhenNoneExistsInTheGroup() {
        saveReturnsArgument();
        when(repository.existsPreferredByCompanyIdAndMachineType(COMPANY, "impresion")).thenReturn(false);
        when(repository.existsPreferredByCompanyIdAndMachineType(COMPANY, "impresion-preajuste")).thenReturn(false);

        Machine created = createUseCase.execute(createCommand("Offset", "impresion", null), authentication);

        assertTrue(created.isPreferred());
    }

    // ---- actualizar ----

    @Test
    void markingCpcMachineAsPreferredClearsPreferredOfBothPrintingTypes() {
        Machine existing = existing(MachineType.IMPRESION_PREAJUSTE, false);
        when(repository.findById(existing.getMachineId())).thenReturn(Optional.of(existing));
        saveReturnsArgument();

        Machine updated = updateUseCase.execute(
                updateCommand(existing.getMachineId(), "impresion-preajuste", true), authentication);

        assertTrue(updated.isPreferred());
        verify(repository).clearPreferredForType(COMPANY, "impresion", existing.getMachineId());
        verify(repository).clearPreferredForType(COMPANY, "impresion-preajuste", existing.getMachineId());
    }

    @Test
    void changingBetweenImpresionAndCpcKeepsPreferredWhenOmitted() {
        Machine existing = existing(MachineType.IMPRESION, true);
        when(repository.findById(existing.getMachineId())).thenReturn(Optional.of(existing));
        saveReturnsArgument();

        Machine updated = updateUseCase.execute(
                updateCommand(existing.getMachineId(), "impresion-preajuste", null), authentication);

        assertTrue(updated.isPreferred());
    }

    @Test
    void changingToUnrelatedTypeDropsPreferredWhenOmitted() {
        Machine existing = existing(MachineType.IMPRESION, true);
        when(repository.findById(existing.getMachineId())).thenReturn(Optional.of(existing));
        saveReturnsArgument();

        Machine updated = updateUseCase.execute(
                updateCommand(existing.getMachineId(), "corte-papel", null), authentication);

        assertFalse(updated.isPreferred());
        verify(repository, never()).clearPreferredForType(anyString(), anyString(), anyString());
    }

    // ---- helpers ----

    private void saveReturnsArgument() {
        when(repository.save(any(Machine.class), eq(USER))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Machine existing(MachineType type, boolean preferred) {
        boolean cpc = type == MachineType.IMPRESION_PREAJUSTE;
        return Machine.createNew(
                COMPANY, "Existente", type, null, null,
                new BigDecimal("100000"), new BigDecimal("10"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("1600"), 0,
                cpc ? 16 : null, cpc ? new BigDecimal("520") : null,
                PrintSheetLimits.NONE, preferred, true,
                LocalDate.of(2026, 11, 1), LocalDateTime.of(2026, 11, 1, 8, 0));
    }

    private static CreateMachineCommand createCommand(String name, String type, Boolean preferred) {
        boolean cpc = "impresion-preajuste".equals(type);
        return new CreateMachineCommand(
                name, type, null, null,
                new BigDecimal("100000"), new BigDecimal("10"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("1600"), 0,
                cpc ? 16 : null, cpc ? new BigDecimal("520") : null,
                null, null, null, null,
                null, null, null,
                preferred, true);
    }

    private static UpdateMachineCommand updateCommand(String machineId, String type, Boolean preferred) {
        boolean cpc = "impresion-preajuste".equals(type);
        return new UpdateMachineCommand(
                machineId, "Existente", type, null, null,
                new BigDecimal("100000"), new BigDecimal("10"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("1600"), 0,
                cpc ? 16 : null, cpc ? new BigDecimal("520") : null,
                null, null, null, null,
                null, null, null,
                preferred, true);
    }
}
