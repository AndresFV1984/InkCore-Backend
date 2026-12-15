package com.inkcore.domain.paper.ports.out;

import com.inkcore.domain.paper.model.PaperCutLayout;

import java.util.List;
import java.util.Optional;

public interface PaperCutLayoutRepositoryPort {

    PaperCutLayout save(PaperCutLayout layout);

    Optional<PaperCutLayout> findById(String paperCutLayoutId);

    List<PaperCutLayout> findByPaperId(String companyId, String paperId);

    /**
     * Todas las asociaciones papel↔despiece de la empresa (ordenadas por papel y fecha de creación).
     * {@code state} null = activas e inactivas.
     */
    List<PaperCutLayout> findAllByCompany(String companyId, Boolean state);

    void deleteById(String paperCutLayoutId);
}
