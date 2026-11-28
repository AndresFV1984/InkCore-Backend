package com.inkcore.infrastructure.out.persistence.companysettings.repository;

import com.inkcore.infrastructure.out.persistence.companysettings.entity.CompanySettingsEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaCompanySettingsRepository extends JpaRepository<CompanySettingsEntity, String> {
}
