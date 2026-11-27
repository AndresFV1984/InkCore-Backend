package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkPresetFeedbackEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "InkPresetFeedbackSuccessEnvelope", description = "Respuesta de feedback CPC")
public record InkPresetFeedbackSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-11-13T17:05:00Z")
        Instant timestamp,
        @Schema(implementation = InkPresetFeedbackEntity.class)
        InkPresetFeedbackEntity data
) {
}
