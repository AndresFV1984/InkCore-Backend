package com.inkcore.infrastructure.out.persistence.accessdevice.repository;

import com.inkcore.infrastructure.out.persistence.accessdevice.entity.AttendanceEventEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface JpaAttendanceEventRepository extends JpaRepository<AttendanceEventEntity, String> {

    Optional<AttendanceEventEntity> findByDeviceIdAndDeviceSerialNo(String deviceId, Long deviceSerialNo);

    Optional<AttendanceEventEntity> findByDeviceIdAndEmployeeNoAndEventTime(
            String deviceId,
            String employeeNo,
            Instant eventTime
    );

    Page<AttendanceEventEntity> findAllByDeviceIdAndCompanyIdOrderByEventTimeDesc(
            String deviceId,
            String companyId,
            Pageable pageable
    );
}