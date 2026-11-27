package com.inkcore.infrastructure.out.persistence.accessdevice.repository;

import com.inkcore.infrastructure.out.persistence.accessdevice.entity.DeviceUserCredentialEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JpaDeviceUserCredentialRepository extends JpaRepository<DeviceUserCredentialEntity, String> {

    List<DeviceUserCredentialEntity> findAllByMapId(String mapId);

    Optional<DeviceUserCredentialEntity> findByMapIdAndCredentialType(String mapId, String credentialType);

    void deleteAllByMapId(String mapId);
}