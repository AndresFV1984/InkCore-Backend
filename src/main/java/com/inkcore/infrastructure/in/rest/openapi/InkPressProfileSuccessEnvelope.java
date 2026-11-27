package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkPressProfileEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "InkPressProfileSuccessEnvelope", description = "Respuesta de un perfil de prensa CPC")
public record InkPressProfileSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-11-13T17:00:00Z")
        Instant timestamp,
        @Schema(implementation = InkPressProfileEntity.class)
        InkPressProfileEntity data
) {
}
