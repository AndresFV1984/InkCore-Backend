package com.inkcore.infrastructure.out.persistence.accessdevice.adapter;

import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.ports.out.AccessDeviceRepositoryPort;
import com.inkcore.domain.shared.PageQuery;
import com.inkcore.domain.shared.PageResult;
import com.inkcore.infrastructure.out.persistence.accessdevice.entity.AccessDeviceEntity;
import com.inkcore.infrastructure.out.persistence.accessdevice.mapper.AccessDevicePersistenceMapper;
import com.inkcore.infrastructure.out.persistence.accessdevice.repository.JpaAccessDeviceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
public class AccessDevicePersistenceAdapter implements AccessDeviceRepositoryPort {

    private final JpaAccessDeviceRepository jpaRepository;
    private final AccessDevicePersistenceMapper mapper;

    public AccessDevicePersistenceAdapter(JpaAccessDeviceRepository jpaRepository, AccessDevicePersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public AccessDevice save(AccessDevice device) {
        AccessDeviceEntity existing = jpaRepository.findById(device.getDeviceId()).orElse(null);
        if (existing == null) {
            AccessDeviceEntity entity = mapper.toNewEntity(device);
            return mapper.toDomain(jpaRepository.save(entity));
        }
        mapper.copyScalars(device, existing);
        return mapper.toDomain(jpaRepository.save(existing));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AccessDevice> findById(String deviceId) {
        return jpaRepository.findById(deviceId).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AccessDevice> findByIdAndCompanyId(String deviceId, String companyId) {
        return jpaRepository.findByDeviceIdAndCompanyId(deviceId, companyId).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AccessDevice> findByWebhookToken(String webhookToken) {
        return jpaRepository.findByWebhookToken(webhookToken).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<AccessDevice> findPageByCompanyId(String companyId, Boolean active, PageQuery pageQuery) {
        PageRequest pageable = PageRequest.of(
                pageQuery.page(),
                pageQuery.size(),
                Sort.by(Sort.Order.desc("active"), Sort.Order.asc("name"))
        );
        Page<AccessDeviceEntity> page = active == null
                ? jpaRepository.findAllByCompanyId(companyId, pageable)
                : jpaRepository.findAllByCompanyIdAndActive(companyId, active, pageable);
        return new PageResult<>(
                page.getContent().stream().map(mapper::toDomain).toList(),
                pageQuery.page(),
                pageQuery.size(),
                page.getTotalElements()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByCompanyIdAndSerialNumberExcludingDevice(String companyId, String serialNumber, String excludeDeviceId) {
        if (serialNumber == null || serialNumber.isBlank()) {
            return false;
        }
        return jpaRepository.existsByCompanyIdAndSerialNumberAndDeviceIdNot(
                companyId.trim(),
                serialNumber.trim(),
                excludeDeviceId
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccessDevice> findActiveDevices() {
        return jpaRepository.findAllActive().stream().map(mapper::toDomain).toList();
    }
}