package com.inkcore.infrastructure.out.persistence.companysettings.adapter;

import com.inkcore.domain.companysettings.model.CompanySettings;
import com.inkcore.domain.companysettings.ports.out.CompanySettingsRepositoryPort;
import com.inkcore.infrastructure.out.persistence.companysettings.entity.CompanySettingsEntity;
import com.inkcore.infrastructure.out.persistence.companysettings.repository.JpaCompanySettingsRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Component
public class CompanySettingsPersistenceAdapter implements CompanySettingsRepositoryPort {

    private final JpaCompanySettingsRepository repository;

    public CompanySettingsPersistenceAdapter(JpaCompanySettingsRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CompanySettings> findByCompanyId(String companyId) {
        if (companyId == null || companyId.isBlank()) {
            return Optional.empty();
        }
        return repository.findById(companyId.trim()).map(this::toDomain);
    }

    @Override
    @Transactional
    public CompanySettings save(CompanySettings settings) {
        CompanySettingsEntity entity = repository.findById(settings.getCompanyId())
                .orElseGet(CompanySettingsEntity::new);
        entity.setCompanyId(settings.getCompanyId());
        entity.setCutTrimMm(settings.getCutTrimMm());
        entity.setPrepressBleedMm(settings.getPrepressBleedMm());
        entity.setUpdatedAt(settings.getUpdatedAt() != null ? settings.getUpdatedAt() : LocalDateTime.now());
        return toDomain(repository.save(entity));
    }

    private CompanySettings toDomain(CompanySettingsEntity entity) {
        return CompanySettings.reconstitute(
                entity.getCompanyId(), entity.getCutTrimMm(), entity.getPrepressBleedMm(), entity.getUpdatedAt());
    }
}
