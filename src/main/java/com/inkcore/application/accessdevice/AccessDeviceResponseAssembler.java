package com.inkcore.application.accessdevice;

import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.model.AttendanceSchedule;
import com.inkcore.domain.accessdevice.ports.out.DeviceAttendanceScheduleRepositoryPort;
import com.inkcore.infrastructure.in.rest.devices.AccessDeviceResponse;
import com.inkcore.infrastructure.in.rest.devices.AttendanceScheduleResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AccessDeviceResponseAssembler {

    private final DeviceAttendanceScheduleRepositoryPort scheduleRepository;

    public AccessDeviceResponseAssembler(DeviceAttendanceScheduleRepositoryPort scheduleRepository) {
        this.scheduleRepository = scheduleRepository;
    }

    public AccessDeviceResponse toResponse(AccessDevice device) {
        List<AttendanceSchedule> schedules = scheduleRepository.findByDeviceId(device.getDeviceId());
        return AccessDeviceResponse.from(device, schedules);
    }

    public List<AttendanceScheduleResponse> schedulesOnly(String deviceId) {
        return scheduleRepository.findByDeviceId(deviceId).stream()
                .map(AttendanceScheduleResponse::from)
                .toList();
    }
}