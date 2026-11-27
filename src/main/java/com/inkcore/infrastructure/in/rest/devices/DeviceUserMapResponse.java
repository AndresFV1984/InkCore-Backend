package com.inkcore.infrastructure.in.rest.devices;

import com.inkcore.domain.accessdevice.model.DeviceUserMap;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "DeviceUserMapResponse", description = "Enrolamiento lógico usuario InkCore ↔ employeeNo del terminal")
public record DeviceUserMapResponse(
        @Schema(example = "access-map-seed-001")
        String mapId,
        @Schema(example = "access-device-seed-001")
        String deviceId,
        @Schema(example = "company-seed-001")
        String companyId,
        String userId,
        @Schema(example = "1001")
        String employeeNo,
        @Schema(allowableValues = {"pending", "synced", "error"}, example = "pending")
        String syncStatus,
        String lastError,
        Instant syncedAt,
        Instant consentAt,
        String consentNote,
        Instant createdAt,
        Instant updatedAt
) {

    public static DeviceUserMapResponse from(DeviceUserMap map) {
        return new DeviceUserMapResponse(
                map.getMapId(),
                map.getDeviceId(),
                map.getCompanyId(),
                map.getUserId(),
                map.getEmployeeNo(),
                map.getSyncStatus(),
                map.getLastError(),
                map.getSyncedAt(),
                map.getConsentAt(),
                map.getConsentNote(),
                map.getCreatedAt(),
                map.getUpdatedAt()
        );
    }
}
