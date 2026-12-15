package com.inkcore.application.paper.usecase;

import com.inkcore.domain.paper.model.PaperCutLayout;
import com.inkcore.domain.paper.ports.out.PaperCutLayoutRepositoryPort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Despieces asociados a todos los papeles de la empresa en una sola consulta (cada fila trae su
 * paperId). Lo usa Corte de papel para listar solo los papeles con un despiece de la medida del
 * tamaño hoja de Preprensa, sin pedir los despieces papel por papel.
 */
@Service
public class ListAllPaperCutLayoutsUseCase {

    private final PaperCutLayoutRepositoryPort repository;
    private final PaperSupport support;

    public ListAllPaperCutLayoutsUseCase(PaperCutLayoutRepositoryPort repository, PaperSupport support) {
        this.repository = repository;
        this.support = support;
    }

    @Transactional(readOnly = true)
    public List<PaperCutLayout> execute(Boolean state, Authentication authentication) {
        String companyId = support.companyId(authentication);
        return repository.findAllByCompany(companyId, state);
    }
}
