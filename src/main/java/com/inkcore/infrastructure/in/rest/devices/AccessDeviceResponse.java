package com.inkcore.infrastructure.in.rest.devices;

import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.model.AttendanceSchedule;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(name = "AccessDeviceResponse", description = "Terminal de acceso. La contraseña nunca se expone.")
public record AccessDeviceResponse(
        @Schema(example = "access-device-seed-001")
        String deviceId,
        @Schema(example = "company-seed-001")
        String companyId,
        @Schema(example = "Portería principal")
        String name,
        @Schema(example = "Terminal demo Hikvision DS-K1T320MFX")
        String description,
        @Schema(example = "Recepción")
        String location,
        @Schema(example = "DS-K1T320MFX")
        String model,
        String serialNumber,
        String firmwareVersion,
        @Schema(example = "192.168.1.64")
        String ipAddress,
        @Schema(example = "80")
        int port,
        @Schema(allowableValues = {"http", "https"}, example = "http")
        String protocol,
        @Schema(example = "false")
        boolean verifyTls,
        @Schema(example = "admin")
        String username,
        @Schema(example = "America/Bogota")
        String timezone,
        @Schema(allowableValues = {"manual", "auto", "manual_auto"}, example = "manual_auto")
        String attendanceMode,
        @Schema(allowableValues = {"check_in", "check_out"}, example = "check_in")
        String defaultDirection,
        @Schema(example = "true")
        boolean webhookEnabled,
        @Schema(
                description = "Base URL pública configurada para el webhook. Null = usar la del servidor.",
                example = "https://inkcore.example.com/InkCore-backend"
        )
        String webhookBaseUrl,
        List<AttendanceScheduleResponse> schedules,
        @Schema(allowableValues = {"online", "offline", "unknown"}, example = "unknown")
        String status,
        Instant lastSeenAt,
        Instant lastEventAt,
        Instant lastSyncAt,
        @Schema(example = "14")
        int syncLogRetentionDays,
        @Schema(example = "200")
        int syncLogMaxPerDevice,
        @Schema(example = "true")
        boolean active,
        String createdBy,
        Instant createdAt,
        Instant updatedAt
) {

    public static AccessDeviceResponse from(AccessDevice device, List<AttendanceSchedule> schedules) {
        List<AttendanceScheduleResponse> scheduleResponses = schedules == null ? List.of()
                : schedules.stream().map(AttendanceScheduleResponse::from).toList();
        return new AccessDeviceResponse(
                device.getDeviceId(),
                device.getCompanyId(),
                device.getName(),
                device.getDescription(),
                device.getLocation(),
                device.getModel(),
                device.getSerialNumber(),
                device.getFirmwareVersion(),
                device.getIpAddress(),
                device.getPort(),
                device.getProtocol(),
                device.isVerifyTls(),
                device.getUsername(),
                device.getTimezone(),
                device.getAttendanceMode(),
                device.getDefaultDirection(),
                device.isWebhookEnabled(),
                device.getWebhookBaseUrl(),
                scheduleResponses,
                device.getStatus(),
                device.getLastSeenAt(),
                device.getLastEventAt(),
                device.getLastSyncAt(),
                device.getSyncLogRetentionDays(),
                device.getSyncLogMaxPerDevice(),
                device.isActive(),
                device.getCreatedBy(),
                device.getCreatedAt(),
                device.getUpdatedAt()
        );
    }
}
