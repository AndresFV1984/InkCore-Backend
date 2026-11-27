package com.inkcore.infrastructure.out.persistence.accessdevice.adapter;

import com.inkcore.domain.accessdevice.model.AttendanceEvent;
import com.inkcore.domain.accessdevice.ports.out.AttendanceEventRepositoryPort;
import com.inkcore.domain.shared.PageQuery;
import com.inkcore.domain.shared.PageResult;
import com.inkcore.infrastructure.out.persistence.accessdevice.mapper.AttendanceEventPersistenceMapper;
import com.inkcore.infrastructure.out.persistence.accessdevice.repository.JpaAttendanceEventRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Component
public class AttendanceEventPersistenceAdapter implements AttendanceEventRepositoryPort {

    private final JpaAttendanceEventRepository jpaRepository;
    private final AttendanceEventPersistenceMapper mapper;

    public AttendanceEventPersistenceAdapter(
            JpaAttendanceEventRepository jpaRepository,
            AttendanceEventPersistenceMapper mapper
    ) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public AttendanceEvent save(AttendanceEvent event) {
        try {
            return mapper.toDomain(jpaRepository.save(mapper.toNewEntity(event)));
        } catch (DataIntegrityViolationException ex) {
            return event;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AttendanceEvent> findByDeviceIdAndDeviceSerialNo(String deviceId, Long deviceSerialNo) {
        return jpaRepository.findByDeviceIdAndDeviceSerialNo(deviceId, deviceSerialNo).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AttendanceEvent> findByDeviceIdEmployeeNoAndEventTime(
            String deviceId,
            String employeeNo,
            Instant eventTime
    ) {
        return jpaRepository.findByDeviceIdAndEmployeeNoAndEventTime(deviceId, employeeNo, eventTime)
                .map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<AttendanceEvent> findPageByDevice(String deviceId, String companyId, PageQuery pageQuery) {
        var page = jpaRepository.findAllByDeviceIdAndCompanyIdOrderByEventTimeDesc(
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
}