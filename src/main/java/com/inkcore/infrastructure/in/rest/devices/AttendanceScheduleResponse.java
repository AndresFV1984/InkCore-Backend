package com.inkcore.infrastructure.in.rest.devices;

import com.inkcore.domain.accessdevice.model.AttendanceSchedule;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(name = "AttendanceScheduleResponse")
public record AttendanceScheduleResponse(
        @Schema(example = "access-sched-seed-001")
        String scheduleId,
        @Schema(example = "access-device-seed-001")
        String deviceId,
        @Schema(example = "company-seed-001")
        String companyId,
        @Schema(allowableValues = {
                "check_in", "check_out", "break_in", "break_out", "overtime_in", "overtime_out"
        }, example = "check_in")
        String status,
        @Schema(example = "06:00")
        String startTime,
        @Schema(example = "10:00")
        String endTime,
        @Schema(example = "[1, 2, 3, 4, 5]")
        List<Integer> daysOfWeek,
        @Schema(example = "true")
        boolean active
) {

    public static AttendanceScheduleResponse from(AttendanceSchedule schedule) {
        return new AttendanceScheduleResponse(
                schedule.getScheduleId(),
                schedule.getDeviceId(),
                schedule.getCompanyId(),
                schedule.getStatus(),
                schedule.formatStartTime(),
                schedule.formatEndTime(),
                schedule.getDaysOfWeekList(),
                schedule.isActive()
        );
    }
}
