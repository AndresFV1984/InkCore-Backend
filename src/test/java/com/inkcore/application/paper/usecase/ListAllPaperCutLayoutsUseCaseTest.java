package com.inkcore.application.paper.usecase;

import com.inkcore.domain.paper.model.PaperCutLayout;
import com.inkcore.domain.paper.ports.out.PaperCutLayoutRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListAllPaperCutLayoutsUseCaseTest {

    @Mock PaperCutLayoutRepositoryPort repository;
    @Mock PaperSupport support;

    private ListAllPaperCutLayoutsUseCase useCase;
    private UsernamePasswordAuthenticationToken auth;

    @BeforeEach
    void setUp() {
        useCase = new ListAllPaperCutLayoutsUseCase(repository, support);
        auth = new UsernamePasswordAuthenticationToken("user-1", "n/a", List.of());
        when(support.companyId(auth)).thenReturn("company-1");
    }

    @Test
    void execute_listsLayoutsOfEveryPaperOfTheCompany() {
        List<PaperCutLayout> rows = List.of(layout("pcl-1", "paper-1"), layout("pcl-2", "paper-2"));
        when(repository.findAllByCompany("company-1", true)).thenReturn(rows);

        List<PaperCutLayout> result = useCase.execute(true, auth);

        assertEquals(2, result.size());
        assertEquals("paper-2", result.get(1).getPaperId());
        verify(repository).findAllByCompany("company-1", true);
    }

    @Test
    void execute_withoutStateReturnsActiveAndInactive() {
        when(repository.findAllByCompany("company-1", null)).thenReturn(List.of());

        useCase.execute(null, auth);

        verify(repository).findAllByCompany("company-1", null);
    }

    private static PaperCutLayout layout(String id, String paperId) {
        LocalDateTime now = LocalDateTime.of(2026, 12, 14, 0, 0);
        return PaperCutLayout.reconstitute(
                id, "company-1", paperId, "cut-1", "vertical", new BigDecimal("2.00"), null, true, now, now);
    }
}
