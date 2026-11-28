package com.inkcore.domain.companysettings.ports.out;

import com.inkcore.domain.companysettings.model.CompanySettings;

import java.util.Optional;

public interface CompanySettingsRepositoryPort {

    Optional<CompanySettings> findByCompanyId(String companyId);

    CompanySettings save(CompanySettings settings);
}
