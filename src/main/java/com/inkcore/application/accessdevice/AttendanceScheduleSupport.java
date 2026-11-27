package com.inkcore.application.accessdevice;

import com.inkcore.application.accessdevice.usecase.ScheduleInput;
import com.inkcore.domain.accessdevice.model.AttendanceSchedule;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class AttendanceScheduleSupport {

    private AttendanceScheduleSupport() {
    }

    public static List<AttendanceSchedule> toSchedules(
            String deviceId,
            String companyId,
            List<ScheduleInput> inputs,
            Instant now
    ) {
        if (inputs == null || inputs.isEmpty()) {
            return List.of();
        }
        List<AttendanceSchedule> schedules = new ArrayList<>(inputs.size());
        for (ScheduleInput input : inputs) {
            schedules.add(AttendanceSchedule.createNew(
                    deviceId,
                    companyId,
                    input.status(),
                    input.startTime(),
                    input.endTime(),
                    input.daysOfWeek(),
                    input.active(),
                    now
            ));
        }
        return schedules;
    }
}