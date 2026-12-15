package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import com.inkcore.infrastructure.in.rest.papertypes.PaperTypeController;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(name = "PaperTypeListSuccessEnvelope", description = "Tipos de papel de la empresa, ordenados por nombre")
public record PaperTypeListSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-12-10T12:00:00Z")
        Instant timestamp,
        @Schema(description = "Tipos de papel")
        List<PaperTypeController.PaperTypeResponse> data
) {
}
