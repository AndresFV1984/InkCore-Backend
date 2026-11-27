package com.inkcore.domain.accessdevice.ports.out;

import com.inkcore.domain.accessdevice.model.AttendanceSchedule;

import java.util.List;

public interface DeviceAttendanceScheduleRepositoryPort {

    List<AttendanceSchedule> findByDeviceId(String deviceId);

    void replaceAllForDevice(String deviceId, String companyId, List<AttendanceSchedule> schedules);
}