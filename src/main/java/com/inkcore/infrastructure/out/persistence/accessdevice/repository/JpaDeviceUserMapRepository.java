package com.inkcore.infrastructure.out.persistence.accessdevice.repository;

import com.inkcore.infrastructure.out.persistence.accessdevice.entity.DeviceUserMapEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JpaDeviceUserMapRepository extends JpaRepository<DeviceUserMapEntity, String> {

    Optional<DeviceUserMapEntity> findByMapIdAndCompanyId(String mapId, String companyId);

    Optional<DeviceUserMapEntity> findByDeviceIdAndUserId(String deviceId, String userId);

    Optional<DeviceUserMapEntity> findByDeviceIdAndEmployeeNo(String deviceId, String employeeNo);

    Page<DeviceUserMapEntity> findAllByDeviceIdAndCompanyId(String deviceId, String companyId, Pageable pageable);

    List<DeviceUserMapEntity> findAllByDeviceId(String deviceId);
}