package com.inkcore.infrastructure.out.persistence.accessdevice.repository;

import com.inkcore.infrastructure.out.persistence.accessdevice.entity.AccessDeviceEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface JpaAccessDeviceRepository extends JpaRepository<AccessDeviceEntity, String> {

    Optional<AccessDeviceEntity> findByDeviceIdAndCompanyId(String deviceId, String companyId);

    Optional<AccessDeviceEntity> findByWebhookToken(String webhookToken);

    Page<AccessDeviceEntity> findAllByCompanyId(String companyId, Pageable pageable);

    Page<AccessDeviceEntity> findAllByCompanyIdAndActive(String companyId, boolean active, Pageable pageable);

    boolean existsByCompanyIdAndSerialNumberAndDeviceIdNot(String companyId, String serialNumber, String deviceId);

    @Query("SELECT d FROM AccessDeviceEntity d WHERE d.active = true")
    List<AccessDeviceEntity> findAllActive();
}