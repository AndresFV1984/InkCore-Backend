package com.inkcore.infrastructure.in.rest.devices;

import com.inkcore.domain.accessdevice.model.AttendanceEvent;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "AttendanceEventResponse", description = "Marcaje de asistencia (UTC)")
public record AttendanceEventResponse(
        @Schema(example = "attendance-event-seed-001")
        String eventId,
        @Schema(example = "access-device-seed-001")
        String deviceId,
        @Schema(example = "company-seed-001")
        String companyId,
        @Schema(example = "1001")
        String employeeNo,
        String userId,
        String employeeName,
        Instant eventTime,
        @Schema(allowableValues = {
                "check_in", "check_out", "break_in", "break_out", "overtime_in", "overtime_out", "unknown"
        }, example = "check_in")
        String attendanceStatus,
        @Schema(example = "cardOrFace")
        String verifyMode,
        @Schema(allowableValues = {"webhook", "poll"}, example = "webhook")
        String receivedVia,
        Instant createdAt
) {

    public static AttendanceEventResponse from(AttendanceEvent event) {
        return new AttendanceEventResponse(
                event.getEventId(),
                event.getDeviceId(),
                event.getCompanyId(),
                event.getEmployeeNo(),
                event.getUserId(),
                event.getEmployeeName(),
                event.getEventTime(),
                event.getAttendanceStatus(),
                event.getVerifyMode(),
                event.getReceivedVia(),
                event.getCreatedAt()
        );
    }
}
