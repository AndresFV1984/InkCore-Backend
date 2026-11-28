package com.inkcore.application.cutrate.usecase;

import com.inkcore.application.shared.AuthenticatedCompanyResolver;
import com.inkcore.domain.cutrate.model.CutRate;
import com.inkcore.domain.cutrate.ports.out.CutRateRepositoryPort;
import com.inkcore.domain.shared.PageQuery;
import com.inkcore.domain.shared.PageResult;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QueryCutRatesUseCase {

    private final CutRateRepositoryPort repository;
    private final AuthenticatedCompanyResolver companyResolver;

    public QueryCutRatesUseCase(CutRateRepositoryPort repository, AuthenticatedCompanyResolver companyResolver) {
        this.repository = repository;
        this.companyResolver = companyResolver;
    }

    /** @param state {@code null} = todas; {@code true}/{@code false} = filtro por estado */
    @Transactional(readOnly = true)
    public PageResult<CutRate> list(Boolean state, PageQuery pageQuery, Authentication authentication) {
        PageQuery query = pageQuery == null ? PageQuery.of(0, PageQuery.DEFAULT_SIZE) : pageQuery;
        return repository.findPageByCompanyId(companyResolver.resolveCompanyId(authentication), state, query);
    }

    @Transactional(readOnly = true)
    public CutRate get(String cutRateId, Authentication authentication) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        return repository.findById(cutRateId)
                .filter(rate -> companyId.equals(rate.getCompanyId()))
                .orElseThrow(() -> new ResourceNotFoundException("CUT_RATE_NOT_FOUND", "Tarifa de corte no encontrada"));
    }
}
