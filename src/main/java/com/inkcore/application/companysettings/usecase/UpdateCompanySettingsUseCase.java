package com.inkcore.application.companysettings.usecase;

import com.inkcore.application.shared.AuthenticatedCompanyResolver;
import com.inkcore.domain.companysettings.model.CompanySettings;
import com.inkcore.domain.companysettings.ports.out.CompanySettingsRepositoryPort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class UpdateCompanySettingsUseCase {

    private final CompanySettingsRepositoryPort repository;
    private final AuthenticatedCompanyResolver companyResolver;
    private final Clock clock;

    public UpdateCompanySettingsUseCase(
            CompanySettingsRepositoryPort repository,
            AuthenticatedCompanyResolver companyResolver,
            Clock clock
    ) {
        this.repository = repository;
        this.companyResolver = companyResolver;
        this.clock = clock;
    }

    @Transactional
    public CompanySettings execute(BigDecimal cutTrimMm, BigDecimal prepressBleedMm, Authentication authentication) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        CompanySettings current = repository.findByCompanyId(companyId)
                .orElseGet(() -> CompanySettings.defaults(companyId));
        return repository.save(current.update(cutTrimMm, prepressBleedMm, LocalDateTime.now(clock)));
    }
}
