package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.devices.AccessDeviceResponse;
import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "AccessDeviceSuccessEnvelope", description = "Respuesta exitosa de un terminal de acceso")
public record AccessDeviceSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-11-20T20:00:00Z")
        Instant timestamp,
        @Schema(implementation = AccessDeviceResponse.class)
        AccessDeviceResponse data
) {
}
