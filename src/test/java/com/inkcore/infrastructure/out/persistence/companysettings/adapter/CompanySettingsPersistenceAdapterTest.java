package com.inkcore.infrastructure.out.persistence.companysettings.adapter;

import com.inkcore.domain.companysettings.model.CompanySettings;
import com.inkcore.infrastructure.out.persistence.companysettings.entity.CompanySettingsEntity;
import com.inkcore.infrastructure.out.persistence.companysettings.repository.JpaCompanySettingsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompanySettingsPersistenceAdapterTest {

    @Mock JpaCompanySettingsRepository repository;

    @Test
    void guardaYRecargaElSangradoPorDefecto() {
        when(repository.findById("company-1")).thenReturn(Optional.empty());
        when(repository.save(any(CompanySettingsEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        CompanySettingsPersistenceAdapter adapter = new CompanySettingsPersistenceAdapter(repository);

        CompanySettings toSave = CompanySettings.defaults("company-1")
                .update(new BigDecimal("0.5"), new BigDecimal("2.75"), LocalDateTime.of(2026, 11, 28, 7, 0));
        CompanySettings saved = adapter.save(toSave);

        ArgumentCaptor<CompanySettingsEntity> captor = ArgumentCaptor.forClass(CompanySettingsEntity.class);
        verify(repository).save(captor.capture());
        assertEquals(new BigDecimal("2.75"), captor.getValue().getPrepressBleedMm());
        assertEquals(new BigDecimal("2.75"), saved.getPrepressBleedMm());
        assertEquals(new BigDecimal("0.50"), saved.getCutTrimMm());
    }

    @Test
    void leeElValorConfiguradoSinReemplazarlo() {
        CompanySettingsEntity entity = new CompanySettingsEntity();
        entity.setCompanyId("company-1");
        entity.setCutTrimMm(BigDecimal.ZERO);
        entity.setPrepressBleedMm(new BigDecimal("5.00"));
        entity.setUpdatedAt(LocalDateTime.of(2026, 11, 28, 7, 0));
        when(repository.findById("company-1")).thenReturn(Optional.of(entity));

        CompanySettings loaded = new CompanySettingsPersistenceAdapter(repository).findByCompanyId("company-1").orElseThrow();
        assertEquals(new BigDecimal("5.00"), loaded.getPrepressBleedMm());
    }
}
