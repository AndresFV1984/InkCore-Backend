package com.inkcore.application.paper.usecase;

import com.inkcore.domain.papertype.model.PaperType;
import com.inkcore.domain.papertype.ports.out.PaperTypeRepositoryPort;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class PaperTypeAssignmentTest {

    @Mock PaperTypeRepositoryPort repository;

    private PaperTypeAssignment assignment;

    private static PaperType type(String id, String companyId, boolean active) {
        return PaperType.reconstitute(id, companyId, id.toUpperCase(), active, LocalDate.of(2026, 11, 28));
    }

    @BeforeEach
    void setUp() {
        assignment = new PaperTypeAssignment(repository);
        lenient().when(repository.findById(anyString())).thenReturn(Optional.empty());
        lenient().when(repository.findById("bond")).thenReturn(Optional.of(type("bond", "company-1", true)));
        lenient().when(repository.findById("viejo")).thenReturn(Optional.of(type("viejo", "company-1", false)));
        lenient().when(repository.findById("ajeno")).thenReturn(Optional.of(type("ajeno", "company-2", true)));
    }

    @Test
    void createRequiresPaperType() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> assignment.forCreate("company-1", "  "));
        assertTrue(ex.getMessage().contains("obligatorio"));
        assertEquals("bond", assignment.forCreate("company-1", " bond "));
    }

    @Test
    void createRejectsInactiveUnknownOrOtherCompanyType() {
        assertThrows(IllegalArgumentException.class, () -> assignment.forCreate("company-1", "viejo"));
        assertThrows(ResourceNotFoundException.class, () -> assignment.forCreate("company-1", "no-existe"));
        assertThrows(ResourceNotFoundException.class, () -> assignment.forCreate("company-1", "ajeno"));
    }

    @Test
    void legacyPaperWithoutTypeKeepsWorkingOnUpdate() {
        assertNull(assignment.forUpdate("company-1", null, null));
        assertEquals("bond", assignment.forUpdate("company-1", "bond", null));
    }

    @Test
    void updateCannotRemoveAnAssignedType() {
        assertThrows(IllegalArgumentException.class, () -> assignment.forUpdate("company-1", null, "bond"));
    }

    @Test
    void inactiveTypeIsKeptOnlyIfThePaperAlreadyHadIt() {
        assertEquals("viejo", assignment.forUpdate("company-1", "viejo", "viejo"));
        assertThrows(IllegalArgumentException.class, () -> assignment.forUpdate("company-1", "viejo", "bond"));
    }
}
