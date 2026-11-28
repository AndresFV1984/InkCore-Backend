package com.inkcore.application.papertype.usecase;

import com.inkcore.application.shared.AuthenticatedCompanyResolver;
import com.inkcore.domain.papertype.exception.PaperTypeConflictException;
import com.inkcore.domain.papertype.model.PaperType;
import com.inkcore.domain.papertype.ports.out.PaperTypeRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaperTypeUseCasesTest {

    @Mock PaperTypeRepositoryPort repository;
    @Mock AuthenticatedCompanyResolver companyResolver;

    private final Authentication auth = new UsernamePasswordAuthenticationToken("user-1", "n/a", List.of());
    private PaperTypeUseCases useCases;

    @BeforeEach
    void setUp() {
        useCases = new PaperTypeUseCases(
                repository, companyResolver, Clock.fixed(Instant.parse("2026-11-28T12:00:00Z"), ZoneOffset.UTC));
        when(companyResolver.resolveCompanyId(auth)).thenReturn("company-1");
    }

    @Test
    void createTrimsNameAndSaves() {
        when(repository.existsByCompanyIdAndName(eq("company-1"), eq("BOND"), anyString())).thenReturn(false);
        when(repository.save(any(PaperType.class))).thenAnswer(inv -> inv.getArgument(0));

        PaperType created = useCases.create("  BOND  ", null, auth);

        assertEquals("BOND", created.getName());
        assertTrue(created.isState());
        assertEquals(LocalDate.of(2026, 11, 28), created.getCreationDate());
    }

    @Test
    void createRejectsDuplicateNameIgnoringCaseAndSpaces() {
        when(repository.existsByCompanyIdAndName(eq("company-1"), eq("bond"), anyString())).thenReturn(true);
        PaperTypeConflictException ex = assertThrows(PaperTypeConflictException.class,
                () -> useCases.create(" bond ", true, auth));
        assertEquals("PAPER_TYPE_NAME_CONFLICT", ex.getCode());
        verify(repository, never()).save(any());
    }

    @Test
    void createRequiresName() {
        assertThrows(IllegalArgumentException.class, () -> useCases.create("   ", true, auth));
    }

    @Test
    void cannotDeleteATypeInUseButCanDeleteAnUnusedOne() {
        PaperType bond = PaperType.reconstitute("t-bond", "company-1", "BOND", true, LocalDate.of(2026, 11, 28));
        when(repository.findById("t-bond")).thenReturn(Optional.of(bond));
        when(repository.countPapersUsing("t-bond")).thenReturn(3L);
        PaperTypeConflictException ex = assertThrows(PaperTypeConflictException.class,
                () -> useCases.delete("t-bond", auth));
        assertEquals("PAPER_TYPE_IN_USE", ex.getCode());
        verify(repository, never()).deleteById(anyString());

        PaperType libre = PaperType.reconstitute("t-libre", "company-1", "LIBRE", true, LocalDate.of(2026, 11, 28));
        when(repository.findById("t-libre")).thenReturn(Optional.of(libre));
        when(repository.countPapersUsing("t-libre")).thenReturn(0L);
        useCases.delete("t-libre", auth);
        verify(repository).deleteById("t-libre");
    }

    @Test
    void listFiltersByStateAndKeepsInactiveWhenNoFilter() {
        when(repository.findAllByCompanyId("company-1")).thenReturn(List.of(
                PaperType.reconstitute("a", "company-1", "BOND", true, null),
                PaperType.reconstitute("b", "company-1", "VIEJO", false, null)
        ));
        assertEquals(2, useCases.list(null, auth).size());
        assertEquals(List.of("BOND"), useCases.list(true, auth).stream().map(PaperType::getName).toList());
        assertEquals("VIEJO", useCases.namesById(auth).get("b"), "un tipo inactivo sigue mostrándose");
    }
}
