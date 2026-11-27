package com.inkcore.infrastructure.out.persistence.accessdevice.adapter;

import com.inkcore.domain.accessdevice.model.DeviceUserCredential;
import com.inkcore.domain.accessdevice.ports.out.DeviceUserCredentialRepositoryPort;
import com.inkcore.infrastructure.out.persistence.accessdevice.entity.DeviceUserCredentialEntity;
import com.inkcore.infrastructure.out.persistence.accessdevice.mapper.DeviceUserCredentialPersistenceMapper;
import com.inkcore.infrastructure.out.persistence.accessdevice.repository.JpaDeviceUserCredentialRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
public class DeviceUserCredentialPersistenceAdapter implements DeviceUserCredentialRepositoryPort {

    private final JpaDeviceUserCredentialRepository jpaRepository;
    private final DeviceUserCredentialPersistenceMapper mapper;

    public DeviceUserCredentialPersistenceAdapter(
            JpaDeviceUserCredentialRepository jpaRepository,
            DeviceUserCredentialPersistenceMapper mapper
    ) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public DeviceUserCredential save(DeviceUserCredential credential) {
        DeviceUserCredentialEntity existing = jpaRepository.findById(credential.getCredentialId()).orElse(null);
        if (existing == null) {
            return mapper.toDomain(jpaRepository.save(mapper.toNewEntity(credential)));
        }
        mapper.copyScalars(credential, existing);
        return mapper.toDomain(jpaRepository.save(existing));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeviceUserCredential> findByMapId(String mapId) {
        return jpaRepository.findAllByMapId(mapId).stream().map(mapper::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DeviceUserCredential> findByMapIdAndType(String mapId, String credentialType) {
        return jpaRepository.findByMapIdAndCredentialType(mapId, credentialType).map(mapper::toDomain);
    }

    @Override
    @Transactional
    public void deleteByMapId(String mapId) {
        jpaRepository.deleteAllByMapId(mapId);
    }

    @Override
    @Transactional
    public void deleteById(String credentialId) {
        jpaRepository.deleteById(credentialId);
    }
}