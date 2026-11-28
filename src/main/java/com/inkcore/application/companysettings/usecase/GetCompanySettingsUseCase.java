package com.inkcore.application.companysettings.usecase;

import com.inkcore.application.shared.AuthenticatedCompanyResolver;
import com.inkcore.domain.companysettings.model.CompanySettings;
import com.inkcore.domain.companysettings.ports.out.CompanySettingsRepositoryPort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetCompanySettingsUseCase {

    private final CompanySettingsRepositoryPort repository;
    private final AuthenticatedCompanyResolver companyResolver;

    public GetCompanySettingsUseCase(
            CompanySettingsRepositoryPort repository,
            AuthenticatedCompanyResolver companyResolver
    ) {
        this.repository = repository;
        this.companyResolver = companyResolver;
    }

    @Transactional(readOnly = true)
    public CompanySettings execute(Authentication authentication) {
        return forCompany(companyResolver.resolveCompanyId(authentication));
    }

    /** Configuración vigente de la compañía (o los valores por defecto si no hay fila). */
    @Transactional(readOnly = true)
    public CompanySettings forCompany(String companyId) {
        return repository.findByCompanyId(companyId)
                .orElseGet(() -> CompanySettings.defaults(companyId));
    }
}
