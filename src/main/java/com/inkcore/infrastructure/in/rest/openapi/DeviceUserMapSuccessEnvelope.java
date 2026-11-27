package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.devices.DeviceUserMapResponse;
import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "DeviceUserMapSuccessEnvelope", description = "Mapa usuario InkCore ↔ employeeNo en el terminal")
public record DeviceUserMapSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-11-20T20:00:00Z")
        Instant timestamp,
        @Schema(implementation = DeviceUserMapResponse.class)
        DeviceUserMapResponse data
) {
}
