package com.inkcore.infrastructure.out.persistence.accessdevice.adapter;

import com.inkcore.domain.accessdevice.model.DeviceSyncLog;
import com.inkcore.domain.accessdevice.ports.out.DeviceSyncLogRepositoryPort;
import com.inkcore.domain.shared.PageQuery;
import com.inkcore.domain.shared.PageResult;
import com.inkcore.infrastructure.out.persistence.accessdevice.mapper.DeviceSyncLogPersistenceMapper;
import com.inkcore.infrastructure.out.persistence.accessdevice.repository.JpaDeviceSyncLogRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
public class DeviceSyncLogPersistenceAdapter implements DeviceSyncLogRepositoryPort {

    private final JpaDeviceSyncLogRepository jpaRepository;
    private final DeviceSyncLogPersistenceMapper mapper;

    public DeviceSyncLogPersistenceAdapter(JpaDeviceSyncLogRepository jpaRepository, DeviceSyncLogPersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public DeviceSyncLog save(DeviceSyncLog log) {
        return mapper.toDomain(jpaRepository.save(mapper.toNewEntity(log)));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<DeviceSyncLog> findPageByDevice(String deviceId, String companyId, PageQuery pageQuery) {
        var page = jpaRepository.findAllByDeviceIdAndCompanyIdOrderByCreatedAtDesc(
                deviceId,
                companyId,
                PageRequest.of(pageQuery.page(), pageQuery.size())
        );
        return new PageResult<>(
                page.getContent().stream().map(mapper::toDomain).toList(),
                pageQuery.page(),
                pageQuery.size(),
                page.getTotalElements()
        );
    }

    @Override
    @Transactional
    public int deleteOlderThanForDevice(String deviceId, Instant cutoff) {
        return jpaRepository.deleteByDeviceIdAndCreatedAtBefore(deviceId, cutoff);
    }

    @Override
    @Transactional
    public int trimExcessForDevice(String deviceId, int maxKeep) {
        if (maxKeep <= 0) {
            return 0;
        }
        long count = jpaRepository.countByDeviceId(deviceId);
        if (count <= maxKeep) {
            return 0;
        }
        return jpaRepository.deleteExcessForDevice(deviceId, maxKeep);
    }
}