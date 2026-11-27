package com.inkcore.infrastructure.in.rest.devices;

import com.inkcore.domain.accessdevice.model.DeviceSyncLog;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(
        name = "DeviceSyncLogResponse",
        description = "Entrada de bitácora (device_sync_logs): test_connection, apply_config, sync_events, webhook errors, etc."
)
public record DeviceSyncLogResponse(
        @Schema(example = "d7e8f9a0-b1c2-4344-d5e6-f7a8b9c0d1e2")
        String logId,
        @Schema(example = "access-device-seed-001")
        String deviceId,
        @Schema(example = "company-seed-001")
        String companyId,
        @Schema(description = "Acción auditada", example = "test_connection")
        String action,
        @Schema(example = "true")
        boolean success,
        @Schema(example = "ISAPI reachable")
        String message,
        Instant createdAt
) {

    public static DeviceSyncLogResponse from(DeviceSyncLog log) {
        return new DeviceSyncLogResponse(
                log.getLogId(),
                log.getDeviceId(),
                log.getCompanyId(),
                log.getAction(),
                log.isSuccess(),
                log.getMessage(),
                log.getCreatedAt()
        );
    }
}
