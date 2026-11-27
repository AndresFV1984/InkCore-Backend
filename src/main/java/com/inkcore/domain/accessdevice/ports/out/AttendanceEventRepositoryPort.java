package com.inkcore.domain.accessdevice.ports.out;

import com.inkcore.domain.accessdevice.model.AttendanceEvent;
import com.inkcore.domain.shared.PageQuery;
import com.inkcore.domain.shared.PageResult;

import java.time.Instant;
import java.util.Optional;

public interface AttendanceEventRepositoryPort {

    AttendanceEvent save(AttendanceEvent event);

    Optional<AttendanceEvent> findByDeviceIdAndDeviceSerialNo(String deviceId, Long deviceSerialNo);

    Optional<AttendanceEvent> findByDeviceIdEmployeeNoAndEventTime(
            String deviceId,
            String employeeNo,
            Instant eventTime
    );

    PageResult<AttendanceEvent> findPageByDevice(String deviceId, String companyId, PageQuery pageQuery);
}