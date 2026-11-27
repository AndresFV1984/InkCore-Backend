package com.inkcore.infrastructure.out.persistence.accessdevice.repository;

import com.inkcore.infrastructure.out.persistence.accessdevice.entity.DeviceAttendanceScheduleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JpaDeviceAttendanceScheduleRepository extends JpaRepository<DeviceAttendanceScheduleEntity, String> {

    List<DeviceAttendanceScheduleEntity> findAllByDeviceIdOrderByStartTimeAsc(String deviceId);

    void deleteAllByDeviceId(String deviceId);
}