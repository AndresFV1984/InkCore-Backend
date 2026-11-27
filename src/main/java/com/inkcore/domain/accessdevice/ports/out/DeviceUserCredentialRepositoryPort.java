package com.inkcore.domain.accessdevice.ports.out;

import com.inkcore.domain.accessdevice.model.DeviceUserCredential;

import java.util.List;
import java.util.Optional;

public interface DeviceUserCredentialRepositoryPort {

    DeviceUserCredential save(DeviceUserCredential credential);

    List<DeviceUserCredential> findByMapId(String mapId);

    Optional<DeviceUserCredential> findByMapIdAndType(String mapId, String credentialType);

    void deleteByMapId(String mapId);

    void deleteById(String credentialId);
}