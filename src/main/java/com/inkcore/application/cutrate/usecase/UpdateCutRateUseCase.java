package com.inkcore.application.cutrate.usecase;

import com.inkcore.application.shared.AuthenticatedCompanyResolver;
import com.inkcore.domain.cutrate.model.CutRate;
import com.inkcore.domain.cutrate.ports.out.CutRateRepositoryPort;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
public class UpdateCutRateUseCase {

    private final CutRateRepositoryPort repository;
    private final CutRateRules rules;
    private final AuthenticatedCompanyResolver companyResolver;

    public UpdateCutRateUseCase(
            CutRateRepositoryPort repository,
            CutRateRules rules,
            AuthenticatedCompanyResolver companyResolver
    ) {
        this.repository = repository;
        this.rules = rules;
        this.companyResolver = companyResolver;
    }

    @Transactional
    public CutRate execute(String cutRateId, CutRateCommand command, Authentication authentication) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        CutRate existing = repository.findById(cutRateId)
                .filter(rate -> companyId.equals(rate.getCompanyId()))
                .orElseThrow(() -> new ResourceNotFoundException("CUT_RATE_NOT_FOUND", "Tarifa de corte no encontrada"));
        CutRate updated = existing.update(
                command.name(),
                command.minSizesPerSheet(),
                command.maxSizesPerSheet(),
                command.cutValue(),
                Objects.requireNonNullElse(command.state(), existing.isState()),
                new CutRate.Tier(command.paperTypeId(), command.packageUnit(), command.sheetsFrom(), command.sheetsTo())
        );
        rules.requireValidSources(updated, existing);
        rules.requireUnique(updated);
        return repository.save(updated);
    }
}
