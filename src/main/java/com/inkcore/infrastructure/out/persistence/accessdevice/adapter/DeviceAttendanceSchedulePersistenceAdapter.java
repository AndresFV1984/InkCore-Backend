package com.inkcore.infrastructure.out.persistence.accessdevice.adapter;

import com.inkcore.domain.accessdevice.model.AttendanceSchedule;
import com.inkcore.domain.accessdevice.ports.out.DeviceAttendanceScheduleRepositoryPort;
import com.inkcore.infrastructure.out.persistence.accessdevice.mapper.DeviceAttendanceSchedulePersistenceMapper;
import com.inkcore.infrastructure.out.persistence.accessdevice.repository.JpaDeviceAttendanceScheduleRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class DeviceAttendanceSchedulePersistenceAdapter implements DeviceAttendanceScheduleRepositoryPort {

    private final JpaDeviceAttendanceScheduleRepository jpaRepository;
    private final DeviceAttendanceSchedulePersistenceMapper mapper;

    public DeviceAttendanceSchedulePersistenceAdapter(
            JpaDeviceAttendanceScheduleRepository jpaRepository,
            DeviceAttendanceSchedulePersistenceMapper mapper
    ) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceSchedule> findByDeviceId(String deviceId) {
        return jpaRepository.findAllByDeviceIdOrderByStartTimeAsc(deviceId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public void replaceAllForDevice(String deviceId, String companyId, List<AttendanceSchedule> schedules) {
        jpaRepository.deleteAllByDeviceId(deviceId);
        if (schedules == null || schedules.isEmpty()) {
            return;
        }
        for (AttendanceSchedule schedule : schedules) {
            if (!deviceId.equals(schedule.getDeviceId()) || !companyId.equals(schedule.getCompanyId())) {
                throw new IllegalArgumentException("Franja no coincide con el terminal");
            }
            jpaRepository.save(mapper.toNewEntity(schedule));
        }
    }
}