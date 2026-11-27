package com.inkcore.infrastructure.out.persistence.accessdevice.adapter;

import com.inkcore.domain.accessdevice.model.DeviceUserMap;
import com.inkcore.domain.accessdevice.ports.out.DeviceUserMapRepositoryPort;
import com.inkcore.domain.shared.PageQuery;
import com.inkcore.domain.shared.PageResult;
import com.inkcore.infrastructure.out.persistence.accessdevice.entity.DeviceUserMapEntity;
import com.inkcore.infrastructure.out.persistence.accessdevice.mapper.DeviceUserMapPersistenceMapper;
import com.inkcore.infrastructure.out.persistence.accessdevice.repository.JpaDeviceUserMapRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
public class DeviceUserMapPersistenceAdapter implements DeviceUserMapRepositoryPort {

    private final JpaDeviceUserMapRepository jpaRepository;
    private final DeviceUserMapPersistenceMapper mapper;

    public DeviceUserMapPersistenceAdapter(JpaDeviceUserMapRepository jpaRepository, DeviceUserMapPersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public DeviceUserMap save(DeviceUserMap map) {
        DeviceUserMapEntity existing = jpaRepository.findById(map.getMapId()).orElse(null);
        if (existing == null) {
            return mapper.toDomain(jpaRepository.save(mapper.toNewEntity(map)));
        }
        mapper.copyScalars(map, existing);
        return mapper.toDomain(jpaRepository.save(existing));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DeviceUserMap> findByIdAndCompanyId(String mapId, String companyId) {
        return jpaRepository.findByMapIdAndCompanyId(mapId, companyId).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DeviceUserMap> findByDeviceIdAndUserId(String deviceId, String userId) {
        return jpaRepository.findByDeviceIdAndUserId(deviceId, userId).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DeviceUserMap> findByDeviceIdAndEmployeeNo(String deviceId, String employeeNo) {
        return jpaRepository.findByDeviceIdAndEmployeeNo(deviceId, employeeNo).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<DeviceUserMap> findPageByDeviceAndCompany(String deviceId, String companyId, PageQuery pageQuery) {
        PageRequest pageable = PageRequest.of(pageQuery.page(), pageQuery.size(), Sort.by("employeeNo"));
        Page<DeviceUserMapEntity> page = jpaRepository.findAllByDeviceIdAndCompanyId(deviceId, companyId, pageable);
        return new PageResult<>(
                page.getContent().stream().map(mapper::toDomain).toList(),
                pageQuery.page(),
                pageQuery.size(),
                page.getTotalElements()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeviceUserMap> findByDeviceId(String deviceId) {
        return jpaRepository.findAllByDeviceId(deviceId).stream().map(mapper::toDomain).toList();
    }

    @Override
    @Transactional
    public void deleteById(String mapId) {
        jpaRepository.deleteById(mapId);
    }
}