package com.inkcore.application.cutrate.usecase;

import com.inkcore.application.shared.AuthenticatedCompanyResolver;
import com.inkcore.domain.cutrate.model.CutRate;
import com.inkcore.domain.cutrate.ports.out.CutRateRepositoryPort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;

@Service
public class CreateCutRateUseCase {

    private final CutRateRepositoryPort repository;
    private final CutRateRules rules;
    private final AuthenticatedCompanyResolver companyResolver;
    private final Clock clock;

    public CreateCutRateUseCase(
            CutRateRepositoryPort repository,
            CutRateRules rules,
            AuthenticatedCompanyResolver companyResolver,
            Clock clock
    ) {
        this.repository = repository;
        this.rules = rules;
        this.companyResolver = companyResolver;
        this.clock = clock;
    }

    @Transactional
    public CutRate execute(CutRateCommand command, Authentication authentication) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        CutRate candidate = CutRate.createNew(
                companyId,
                command.name(),
                command.minSizesPerSheet(),
                command.maxSizesPerSheet(),
                command.cutValue(),
                Objects.requireNonNullElse(command.state(), true),
                LocalDate.now(clock),
                new CutRate.Tier(command.paperTypeId(), command.packageUnit(), command.sheetsFrom(), command.sheetsTo())
        );
        rules.requireValidSources(candidate, null);
        rules.requireUnique(candidate);
        return repository.save(candidate);
    }
}
