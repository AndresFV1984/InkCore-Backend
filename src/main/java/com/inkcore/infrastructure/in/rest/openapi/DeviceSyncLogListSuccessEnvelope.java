package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.devices.DeviceSyncLogResponse;
import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import com.inkcore.infrastructure.in.rest.shared.PageResponse;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "DeviceSyncLogListSuccessEnvelope",
        description = "Bitácora paginada de sync/acciones/errores del terminal (device_sync_logs)")
public record DeviceSyncLogListSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-11-20T20:00:00Z")
        Instant timestamp,
        @Schema(description = "Página de logs")
        PageResponse<DeviceSyncLogResponse> data
) {
}
