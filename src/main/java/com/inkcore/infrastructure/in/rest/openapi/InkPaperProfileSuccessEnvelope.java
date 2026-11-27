package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkPaperProfileEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "InkPaperProfileSuccessEnvelope", description = "Respuesta de un perfil papel/tinta CPC")
public record InkPaperProfileSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-11-13T17:00:00Z")
        Instant timestamp,
        @Schema(implementation = InkPaperProfileEntity.class)
        InkPaperProfileEntity data
) {
}
