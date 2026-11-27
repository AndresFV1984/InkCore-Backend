package com.inkcore.infrastructure.out.persistence.accessdevice.mapper;

import com.inkcore.domain.accessdevice.model.AttendanceSchedule;
import com.inkcore.infrastructure.out.persistence.accessdevice.entity.DeviceAttendanceScheduleEntity;
import org.springframework.stereotype.Component;

@Component
public class DeviceAttendanceSchedulePersistenceMapper {

    public DeviceAttendanceScheduleEntity toNewEntity(AttendanceSchedule schedule) {
        DeviceAttendanceScheduleEntity e = new DeviceAttendanceScheduleEntity();
        copyScalars(schedule, e);
        return e;
    }

    public void copyScalars(AttendanceSchedule schedule, DeviceAttendanceScheduleEntity e) {
        e.setScheduleId(schedule.getScheduleId());
        e.setDeviceId(schedule.getDeviceId());
        e.setCompanyId(schedule.getCompanyId());
        e.setStatus(schedule.getStatus());
        e.setStartTime(schedule.getStartTime());
        e.setEndTime(schedule.getEndTime());
        e.setDaysOfWeek(toShortArray(schedule.getDaysOfWeek()));
        e.setActive(schedule.isActive());
        e.setCreatedAt(schedule.getCreatedAt());
        e.setUpdatedAt(schedule.getUpdatedAt());
    }

    public AttendanceSchedule toDomain(DeviceAttendanceScheduleEntity e) {
        return AttendanceSchedule.reconstitute(
                e.getScheduleId(),
                e.getDeviceId(),
                e.getCompanyId(),
                e.getStatus(),
                e.getStartTime(),
                e.getEndTime(),
                toIntArray(e.getDaysOfWeek()),
                e.isActive(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }

    private static short[] toShortArray(int[] days) {
        if (days == null) {
            return new short[0];
        }
        short[] out = new short[days.length];
        for (int i = 0; i < days.length; i++) {
            out[i] = (short) days[i];
        }
        return out;
    }

    private static int[] toIntArray(short[] days) {
        if (days == null) {
            return new int[0];
        }
        int[] out = new int[days.length];
        for (int i = 0; i < days.length; i++) {
            out[i] = days[i];
        }
        return out;
    }
}